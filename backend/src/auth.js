const jwt = require('jsonwebtoken');
const { pool } = require('./db');

const JWT_SECRET = process.env.JWT_SECRET;
if (!JWT_SECRET) {
  throw new Error('Falta la variable de entorno JWT_SECRET');
}
const TOKEN_TTL = process.env.TOKEN_TTL || '12h';

function signToken(user) {
  return jwt.sign({ sub: String(user.id), rol: user.rol }, JWT_SECRET, { expiresIn: TOKEN_TTL });
}

/**
 * Exige `Authorization: Bearer <token>` y que el usuario siga activo.
 * Se consulta la base en cada request para que desactivar a alguien tenga efecto inmediato.
 */
async function requireAuth(req, res, next) {
  const header = req.get('Authorization') || '';
  const [scheme, token] = header.split(' ');
  if (scheme !== 'Bearer' || !token) {
    return res.status(401).json({ error: 'Token requerido' });
  }
  let payload;
  try {
    payload = jwt.verify(token, JWT_SECRET);
  } catch {
    return res.status(401).json({ error: 'Token inválido o expirado' });
  }
  try {
    const { rows } = await pool.query(
      'SELECT id, nombre, correo, rol, activo FROM usuario WHERE id = $1',
      [payload.sub]
    );
    const user = rows[0];
    if (!user || !user.activo) {
      return res.status(401).json({ error: 'Usuario inactivo o inexistente' });
    }
    req.user = user;
    return next();
  } catch (err) {
    return next(err);
  }
}

/** Los permisos por rol se validan en el servidor (la app solo oculta opciones). */
function requireRole(...roles) {
  return (req, res, next) => {
    if (!roles.includes(req.user.rol)) {
      return res.status(403).json({ error: 'No tienes permiso para esta acción' });
    }
    return next();
  };
}

module.exports = { signToken, requireAuth, requireRole };
