// Pruebas de integración contra una base PostgreSQL real.
// Uso: DATABASE_URL=postgres://... JWT_SECRET=test npm test   (¡usa una base de pruebas, se vacía!)
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const { randomUUID } = require('node:crypto');

process.env.JWT_SECRET = process.env.JWT_SECRET || 'test-secret';
const { pool, migrateAndSeed } = require('../src/db');
const { app } = require('../src/server');

let server;
let base;

async function call(method, path, body, token) {
  const res = await fetch(base + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  return { status: res.status, body: text ? JSON.parse(text) : null };
}

const login = async (correo, clave) => (await call('POST', '/auth/login', { correo, clave })).body;

function movimiento(overrides = {}) {
  return {
    uuid_cliente: randomUUID(),
    tipo: 'ENTRADA',
    motivo: 'RECEPCION_PROVEEDOR',
    cantidad: 10,
    fecha_hora: new Date().toISOString(),
    id_usuario_registra: 1,
    id_usuario_retira: null,
    lote: {
      numero_lote: 'L-001',
      fecha_vencimiento: '2027-06-30',
      precio_unitario: 1500,
      producto: { sku: 'SKU-1', nombre: 'Paracetamol 500 mg', tipo: 'BE', codigo_barras: '7800000000017', stock_minimo: 5 },
    },
    recepcion: { proveedor: 'MEDIVEN', n_documento: 'GD-123' },
    ...overrides,
  };
}

before(async () => {
  await pool.query('DROP TABLE IF EXISTS movimiento, lote, producto, proveedor, usuario CASCADE; DROP TYPE IF EXISTS rol_usuario');
  await migrateAndSeed();
  server = app.listen(0);
  base = `http://127.0.0.1:${server.address().port}`;
});

after(async () => {
  server.close();
  await pool.end();
});

test('health responde con la base conectada', async () => {
  const r = await call('GET', '/health');
  assert.equal(r.status, 200);
  assert.deepEqual(r.body, { ok: true, db: true });
});

test('login correcto devuelve token y usuario sin hash', async () => {
  const r = await call('POST', '/auth/login', { correo: 'ADMIN@farmaciax.cl', clave: 'Admin123' });
  assert.equal(r.status, 200);
  assert.ok(r.body.token);
  assert.deepEqual(r.body.usuario, { id: 1, nombre: 'Administrador Demo', correo: 'admin@farmaciax.cl', rol: 'ADMINISTRADOR', activo: true });
});

test('login incorrecto devuelve 401', async () => {
  const r = await call('POST', '/auth/login', { correo: 'admin@farmaciax.cl', clave: 'mala' });
  assert.equal(r.status, 401);
});

test('rutas protegidas exigen token', async () => {
  assert.equal((await call('GET', '/users')).status, 401);
  assert.equal((await call('GET', '/users', null, 'basura')).status, 401);
});

test('gestión de usuarios: solo administrador, 409 por correo repetido, desactivar', async () => {
  const admin = await login('admin@farmaciax.cl', 'Admin123');
  const bodega = await login('bodega@farmaciax.cl', 'Bodega123');

  const nuevo = { nombre: 'Lesly', correo: 'lesly@farmaciax.cl', clave: 'Clave123', rol: 'QUIMICO_FARMACEUTICO' };
  assert.equal((await call('POST', '/users', nuevo, bodega.token)).status, 403);

  const creado = await call('POST', '/users', nuevo, admin.token);
  assert.equal(creado.status, 201);
  assert.equal(creado.body.activo, true);
  assert.equal((await call('POST', '/users', nuevo, admin.token)).status, 409);

  const off = await call('PATCH', `/users/${creado.body.id}`, { activo: false }, admin.token);
  assert.equal(off.body.activo, false);
  assert.equal((await call('POST', '/auth/login', { correo: nuevo.correo, clave: nuevo.clave })).status, 401);

  const activos = await call('GET', '/users?activo=true', null, bodega.token);
  assert.ok(activos.body.every((u) => u.activo));
  assert.ok(!activos.body.some((u) => u.correo === nuevo.correo));

  assert.equal((await call('PATCH', '/users/1', { activo: false }, admin.token)).status, 400);
});

test('sync: OK, DUPLICADO, salida, stock insuficiente y corrección', async () => {
  const bodega = await login('bodega@farmaciax.cl', 'Bodega123');
  const t = bodega.token;
  const uid = bodega.usuario.id;

  const entrada = movimiento({ id_usuario_registra: uid });
  let r = await call('POST', '/movements/sync', { movimientos: [entrada] }, t);
  assert.deepEqual(r.body.resultados, [{ uuid_cliente: entrada.uuid_cliente, estado: 'OK', error: null }]);

  // Reenvío idempotente
  r = await call('POST', '/movements/sync', { movimientos: [entrada] }, t);
  assert.equal(r.body.resultados[0].estado, 'DUPLICADO');

  const salida = movimiento({
    id_usuario_registra: uid, id_usuario_retira: 2, tipo: 'SALIDA', motivo: 'VENTA_LIBRE', cantidad: 4, recepcion: null,
  });
  const excesiva = movimiento({
    id_usuario_registra: uid, id_usuario_retira: 2, tipo: 'SALIDA', motivo: 'VENTA_LIBRE', cantidad: 100, recepcion: null,
  });
  const sinSku = movimiento({ id_usuario_registra: uid });
  sinSku.lote = { ...sinSku.lote, producto: { ...sinSku.lote.producto, sku: '' } };

  r = await call('POST', '/movements/sync', { movimientos: [salida, excesiva, sinSku] }, t);
  const [a, b, c] = r.body.resultados;
  assert.equal(a.estado, 'OK');
  assert.equal(b.estado, 'RECHAZADO');
  assert.match(b.error, /Stock insuficiente/);
  assert.equal(c.estado, 'RECHAZADO');

  // Corrección del rechazado: se acepta sin tocar stock
  const correccion = movimiento({
    id_usuario_registra: uid, tipo: 'ENTRADA', motivo: 'CORRECCION', cantidad: 100, recepcion: null,
    corrige_uuid: excesiva.uuid_cliente,
  });
  r = await call('POST', '/movements/sync', { movimientos: [correccion] }, t);
  assert.equal(r.body.resultados[0].estado, 'OK');

  const stock = await call('GET', '/stock', null, t);
  const p = stock.body.find((x) => x.sku === 'SKU-1');
  assert.equal(p.stock_total, 6); // 10 - 4; la corrección no suma

  // Mismo lote con otro vencimiento → rechazado
  const otroVenc = movimiento({ id_usuario_registra: uid });
  otroVenc.lote = { ...otroVenc.lote, fecha_vencimiento: '2028-01-01' };
  r = await call('POST', '/movements/sync', { movimientos: [otroVenc] }, t);
  assert.equal(r.body.resultados[0].estado, 'RECHAZADO');

  const movs = await call('GET', '/movements', null, t);
  assert.equal(movs.body.length, 3);
});
