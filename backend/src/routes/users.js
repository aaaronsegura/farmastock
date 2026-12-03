const express = require('express');
const bcrypt = require('bcryptjs');
const { pool } = require('../db');
const { signToken, requireAuth, requireRole } = require('../auth');

const ROLES = ['ADMINISTRADOR', 'QUIMICO_FARMACEUTICO', 'BODEGUERO'];
const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/** Nunca se devuelve la clave ni el hash. */
const toDto = (u) => ({ id: Number(u.id), nombre: u.nombre, correo: u.correo, rol: u.rol, activo: u.activo });

const router = express.Router();

// POST /auth/login  { correo, clave } → { token, usuario }
router.post('/auth/login', async (req, res, next) => {
  try {
    const correo = String(req.body?.correo || '').trim().toLowerCase();
    const clave = String(req.body?.clave || '');
    if (!correo || !clave) {
      return res.status(400).json({ error: 'correo y clave son obligatorios' });
    }
    const { rows } = await pool.query('SELECT * FROM usuario WHERE correo = $1', [correo]);
    const user = rows[0];
    // Mismo mensaje para correo inexistente, clave errónea o usuario inactivo: no se filtra qué falló.
    const ok = user && user.activo && (await bcrypt.compare(clave, user.clave_hash));
    if (!ok) {
      return res.status(401).json({ error: 'Credenciales incorrectas' });
    }
    return res.json({ token: signToken(user), usuario: toDto(user) });
  } catch (err) {
    return next(err);
  }
});

// GET /users[?activo=true|false]  (cualquier usuario autenticado: se usa para elegir "quién retira")
router.get('/users', requireAuth, async (req, res, next) => {
  try {
    const { activo } = req.query;
    let sql = 'SELECT id, nombre, correo, rol, activo FROM usuario';
    const params = [];
    if (activo === 'true' || activo === 'false') {
      sql += ' WHERE activo = $1';
      params.push(activo === 'true');
    }
    sql += ' ORDER BY nombre';
    const { rows } = await pool.query(sql, params);
    return res.json(rows.map(toDto));
  } catch (err) {
    return next(err);
  }
});

// POST /users  { nombre, correo, clave, rol }  (solo ADMINISTRADOR)
router.post('/users', requireAuth, requireRole('ADMINISTRADOR'), async (req, res, next) => {
  try {
    const nombre = String(req.body?.nombre || '').trim();
    const correo = String(req.body?.correo || '').trim().toLowerCase();
    const clave = String(req.body?.clave || '');
    const rol = String(req.body?.rol || '');
    if (!nombre || !EMAIL_RE.test(correo) || clave.length < 6 || !ROLES.includes(rol)) {
      return res.status(400).json({ error: 'Datos inválidos: nombre, correo válido, clave de 6+ caracteres y rol' });
    }
    const hash = await bcrypt.hash(clave, 10);
    try {
      const { rows } = await pool.query(
        `INSERT INTO usuario (nombre, correo, clave_hash, rol) VALUES ($1, $2, $3, $4)
         RETURNING id, nombre, correo, rol, activo`,
        [nombre, correo, hash, rol]
      );
      return res.status(201).json(toDto(rows[0]));
    } catch (err) {
      if (err.code === '23505') return res.status(409).json({ error: 'El correo ya está registrado' });
      throw err;
    }
  } catch (err) {
    return next(err);
  }
});

// PATCH /users/:id  { activo }  (solo ADMINISTRADOR; no puede desactivarse a sí mismo)
router.patch('/users/:id', requireAuth, requireRole('ADMINISTRADOR'), async (req, res, next) => {
  try {
    const id = Number(req.params.id);
    if (!Number.isInteger(id) || typeof req.body?.activo !== 'boolean') {
      return res.status(400).json({ error: 'Se espera { activo: true|false }' });
    }
    if (id === Number(req.user.id) && req.body.activo === false) {
      return res.status(400).json({ error: 'No puedes desactivar tu propia cuenta' });
    }
    const { rows } = await pool.query(
      'UPDATE usuario SET activo = $1 WHERE id = $2 RETURNING id, nombre, correo, rol, activo',
      [req.body.activo, id]
    );
    if (!rows[0]) return res.status(404).json({ error: 'Usuario no encontrado' });
    return res.json(toDto(rows[0]));
  } catch (err) {
    return next(err);
  }
});

module.exports = router;
