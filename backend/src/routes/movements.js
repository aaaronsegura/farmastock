const express = require('express');
const { withTransaction, pool } = require('../db');
const { requireAuth } = require('../auth');

const MAX_BATCH = 200; // la app envía lotes de 50
const REASONS = new Set([
  'RECEPCION_PROVEEDOR', 'VENTA_LIBRE', 'RECETA_SIMPLE', 'RECETA_RETENIDA', 'RECETA_CHEQUE',
  'RETIRO_ALERTA_ISP', 'MERMA_VENCIMIENTO', 'DEVOLUCION_PROVEEDOR', 'CORRECCION',
]);
const DATE_RE = /^\d{4}-\d{2}-\d{2}$/;

/** Error de negocio: el movimiento se marca RECHAZADO con este mensaje. */
class Rejected extends Error {}

const isPositiveInt = (v) => Number.isInteger(v) && v > 0;

function validate(m) {
  if (!m || typeof m !== 'object') return 'Movimiento inválido';
  if (typeof m.uuid_cliente !== 'string' || !m.uuid_cliente || m.uuid_cliente.length > 64) return 'uuid_cliente inválido';
  if (!['ENTRADA', 'SALIDA'].includes(m.tipo)) return 'tipo debe ser ENTRADA o SALIDA';
  if (!REASONS.has(m.motivo)) return 'motivo desconocido';
  if (!isPositiveInt(m.cantidad)) return 'cantidad debe ser un entero mayor que 0';
  if (Number.isNaN(Date.parse(m.fecha_hora))) return 'fecha_hora inválida';
  if (!isPositiveInt(m.id_usuario_registra)) return 'id_usuario_registra inválido';
  if (m.id_usuario_retira != null && !isPositiveInt(m.id_usuario_retira)) return 'id_usuario_retira inválido';
  const lote = m.lote;
  if (!lote || typeof lote.numero_lote !== 'string' || !lote.numero_lote.trim()) return 'numero_lote obligatorio';
  if (!DATE_RE.test(lote.fecha_vencimiento || '')) return 'fecha_vencimiento debe ser AAAA-MM-DD';
  if (!Number.isInteger(lote.precio_unitario) || lote.precio_unitario < 0) return 'precio_unitario inválido';
  const p = lote.producto;
  if (!p || typeof p.sku !== 'string' || !p.sku.trim()) return 'SKU desconocido';
  if (typeof p.nombre !== 'string' || !p.nombre.trim()) return 'nombre de producto obligatorio';
  if (!['BE', 'MARCA'].includes(p.tipo)) return 'tipo de producto debe ser BE o MARCA';
  return null;
}

async function applyMovement(client, m) {
  // Idempotencia: si el uuid ya existe, no se vuelve a aplicar.
  const dup = await client.query('SELECT 1 FROM movimiento WHERE uuid_cliente = $1', [m.uuid_cliente]);
  if (dup.rowCount > 0) return { estado: 'DUPLICADO', error: null };

  const users = await client.query('SELECT id, activo FROM usuario WHERE id = ANY($1::bigint[])',
    [[m.id_usuario_registra, m.id_usuario_retira].filter((x) => x != null)]);
  const known = new Set(users.rows.map((u) => Number(u.id)));
  if (!known.has(m.id_usuario_registra)) throw new Rejected('Usuario que registra no existe en el servidor');
  if (m.id_usuario_retira != null && !known.has(m.id_usuario_retira)) throw new Rejected('Usuario que retira no existe en el servidor');

  const p = m.lote.producto;
  // Producto por clave natural (sku). Celdas vacías no pisan datos existentes.
  const prod = await client.query(
    `INSERT INTO producto (sku, nombre, tipo, codigo_barras, codigo_interno, stock_minimo)
     VALUES ($1, $2, $3, $4, $5, $6)
     ON CONFLICT (sku) DO UPDATE SET
       nombre = EXCLUDED.nombre,
       tipo = EXCLUDED.tipo,
       codigo_barras = COALESCE(EXCLUDED.codigo_barras, producto.codigo_barras),
       codigo_interno = COALESCE(EXCLUDED.codigo_interno, producto.codigo_interno),
       stock_minimo = EXCLUDED.stock_minimo
     RETURNING id`,
    [p.sku.trim(), p.nombre.trim(), p.tipo, p.codigo_barras || null, p.codigo_interno || null,
      Number.isInteger(p.stock_minimo) && p.stock_minimo >= 0 ? p.stock_minimo : 0]
  );
  const productoId = prod.rows[0].id;

  const l = m.lote;
  const numeroLote = l.numero_lote.trim();
  // Lote por clave natural (sku + numero_lote), bloqueado para evitar carreras entre dispositivos.
  let lot = (await client.query(
    `SELECT id, to_char(fecha_vencimiento, 'YYYY-MM-DD') AS venc, stock_actual
     FROM lote WHERE producto_id = $1 AND numero_lote = $2 FOR UPDATE`,
    [productoId, numeroLote]
  )).rows[0];

  const isCorrection = typeof m.corrige_uuid === 'string' && m.corrige_uuid.length > 0;

  if (!lot) {
    if (m.tipo === 'SALIDA' && !isCorrection) throw new Rejected(`El lote ${numeroLote} no existe en el servidor`);
    lot = (await client.query(
      `INSERT INTO lote (producto_id, numero_lote, fecha_vencimiento, precio_unitario, stock_actual)
       VALUES ($1, $2, $3, $4, 0) RETURNING id, stock_actual`,
      [productoId, numeroLote, l.fecha_vencimiento, l.precio_unitario]
    )).rows[0];
  } else if (lot.venc !== l.fecha_vencimiento) {
    throw new Rejected(`El lote ${numeroLote} ya existe con vencimiento ${lot.venc}`);
  }

  // Las correcciones anulan un movimiento que el servidor rechazó: se registran sin tocar stock.
  if (!isCorrection) {
    if (m.tipo === 'ENTRADA') {
      await client.query('UPDATE lote SET stock_actual = stock_actual + $1 WHERE id = $2', [m.cantidad, lot.id]);
    } else {
      const upd = await client.query(
        'UPDATE lote SET stock_actual = stock_actual - $1 WHERE id = $2 AND stock_actual >= $1',
        [m.cantidad, lot.id]
      );
      if (upd.rowCount === 0) throw new Rejected('Stock insuficiente en el servidor para esta salida');
    }
  }

  let proveedorId = null;
  if (m.recepcion?.proveedor) {
    const prov = await client.query(
      `INSERT INTO proveedor (nombre) VALUES ($1)
       ON CONFLICT (nombre) DO UPDATE SET nombre = EXCLUDED.nombre RETURNING id`,
      [String(m.recepcion.proveedor).trim()]
    );
    proveedorId = prov.rows[0].id;
  }

  await client.query(
    `INSERT INTO movimiento (uuid_cliente, tipo, motivo, cantidad, fecha_hora, lote_id, id_usuario_registra,
       id_usuario_retira, proveedor_id, n_documento, observacion, corrige_uuid, aplica_stock)
     VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13)`,
    [m.uuid_cliente, m.tipo, m.motivo, m.cantidad, m.fecha_hora, lot.id, m.id_usuario_registra,
      m.id_usuario_retira ?? null, proveedorId, m.recepcion?.n_documento ?? null, m.observacion ?? null,
      isCorrection ? m.corrige_uuid : null, !isCorrection]
  );
  return { estado: 'OK', error: null };
}

const router = express.Router();

// POST /movements/sync  { movimientos: [...] } → { resultados: [{ uuid_cliente, estado, error }] }
// Cada movimiento va en su propia transacción: uno rechazado no bloquea al resto del lote.
router.post('/movements/sync', requireAuth, async (req, res, next) => {
  const movimientos = req.body?.movimientos;
  if (!Array.isArray(movimientos)) return res.status(400).json({ error: 'Se espera { movimientos: [...] }' });
  if (movimientos.length > MAX_BATCH) return res.status(413).json({ error: `Máximo ${MAX_BATCH} movimientos por envío` });

  try {
    // Orden cronológico: una entrada registrada antes que su salida debe aplicarse primero.
    const ordered = [...movimientos].sort((a, b) => (Date.parse(a?.fecha_hora) || 0) - (Date.parse(b?.fecha_hora) || 0));
    const byUuid = new Map();
    for (const m of ordered) {
      const uuid = typeof m?.uuid_cliente === 'string' ? m.uuid_cliente : '';
      if (byUuid.has(uuid)) continue; // uuid repetido dentro del mismo envío
      const invalid = validate(m);
      if (invalid) {
        byUuid.set(uuid, { uuid_cliente: uuid, estado: 'RECHAZADO', error: invalid });
        continue;
      }
      try {
        const r = await withTransaction((client) => applyMovement(client, m));
        byUuid.set(uuid, { uuid_cliente: uuid, ...r });
      } catch (err) {
        if (err instanceof Rejected) {
          byUuid.set(uuid, { uuid_cliente: uuid, estado: 'RECHAZADO', error: err.message });
        } else if (err.code === '23505') {
          // Dos envíos simultáneos del mismo uuid: el otro ganó.
          byUuid.set(uuid, { uuid_cliente: uuid, estado: 'DUPLICADO', error: null });
        } else {
          throw err;
        }
      }
    }
    // Respuesta en el mismo orden en que llegaron.
    const resumen = [...byUuid.values()].reduce((acc, r) => ({ ...acc, [r.estado]: (acc[r.estado] || 0) + 1 }), {});
    console.log(`sync usuario=${req.user.id} recibidos=${movimientos.length}`, JSON.stringify(resumen),
      [...byUuid.values()].filter((r) => r.error).map((r) => r.error).slice(0, 5));
    const resultados = movimientos.map((m) => byUuid.get(typeof m?.uuid_cliente === 'string' ? m.uuid_cliente : ''));
    return res.json({ resultados });
  } catch (err) {
    return next(err);
  }
});

// GET /stock  → productos con sus lotes y stock en el servidor (útil para demostrar que la sincronización llegó)
router.get('/stock', requireAuth, async (req, res, next) => {
  try {
    const { rows } = await pool.query(
      `SELECT p.sku, p.nombre, p.tipo, p.stock_minimo,
              COALESCE(SUM(l.stock_actual), 0)::int AS stock_total,
              COALESCE(json_agg(json_build_object(
                'numero_lote', l.numero_lote,
                'fecha_vencimiento', to_char(l.fecha_vencimiento, 'YYYY-MM-DD'),
                'stock_actual', l.stock_actual) ORDER BY l.fecha_vencimiento)
                FILTER (WHERE l.id IS NOT NULL), '[]') AS lotes
       FROM producto p LEFT JOIN lote l ON l.producto_id = p.id
       GROUP BY p.id ORDER BY p.nombre`
    );
    return res.json(rows);
  } catch (err) {
    return next(err);
  }
});

// GET /movements?limit=50  → últimos movimientos con quién registró y quién retiró (trazabilidad, RF-14)
router.get('/movements', requireAuth, async (req, res, next) => {
  try {
    const limit = Math.min(Math.max(parseInt(req.query.limit, 10) || 50, 1), 500);
    const { rows } = await pool.query(
      `SELECT m.uuid_cliente, m.tipo, m.motivo, m.cantidad, m.fecha_hora, m.aplica_stock,
              p.sku, p.nombre AS producto, l.numero_lote,
              ur.nombre AS registra, ut.nombre AS retira, pv.nombre AS proveedor, m.n_documento
       FROM movimiento m
       JOIN lote l ON l.id = m.lote_id
       JOIN producto p ON p.id = l.producto_id
       JOIN usuario ur ON ur.id = m.id_usuario_registra
       LEFT JOIN usuario ut ON ut.id = m.id_usuario_retira
       LEFT JOIN proveedor pv ON pv.id = m.proveedor_id
       ORDER BY m.fecha_hora DESC LIMIT $1`,
      [limit]
    );
    return res.json(rows);
  } catch (err) {
    return next(err);
  }
});

module.exports = router;
