const fs = require('fs');
const path = require('path');
const bcrypt = require('bcryptjs');
const { Pool } = require('pg');

if (!process.env.DATABASE_URL) {
  throw new Error('Falta la variable de entorno DATABASE_URL');
}

// En Render la URL interna no usa SSL; la externa sí (DATABASE_SSL=true).
const pool = new Pool({
  connectionString: process.env.DATABASE_URL,
  ssl: process.env.DATABASE_SSL === 'true' ? { rejectUnauthorized: false } : false,
  max: 5,
});

/** Ejecuta fn dentro de una transacción y libera la conexión siempre. */
async function withTransaction(fn) {
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const result = await fn(client);
    await client.query('COMMIT');
    return result;
  } catch (err) {
    await client.query('ROLLBACK').catch(() => {});
    throw err;
  } finally {
    client.release();
  }
}

/** Usuarios iniciales: solo se crean si la tabla está vacía. Las claves se pueden cambiar con variables de entorno. */
const SEED_USERS = [
  ['Administrador Demo', 'admin@farmaciax.cl', process.env.SEED_ADMIN_PASSWORD || 'Admin123', 'ADMINISTRADOR'],
  ['Químico Demo', 'qf@farmaciax.cl', process.env.SEED_QF_PASSWORD || 'Quimico123', 'QUIMICO_FARMACEUTICO'],
  ['Bodeguero Demo', 'bodega@farmaciax.cl', process.env.SEED_BODEGA_PASSWORD || 'Bodega123', 'BODEGUERO'],
];

const SEED_PROVIDERS = ['MEDIVEN', 'PROVEFARMA', 'ÑUÑOA', 'CENABAST'];

async function migrateAndSeed() {
  const schema = fs.readFileSync(path.join(__dirname, 'schema.sql'), 'utf8');
  await pool.query(schema);

  const { rows } = await pool.query('SELECT COUNT(*)::int AS n FROM usuario');
  if (rows[0].n === 0) {
    for (const [nombre, correo, clave, rol] of SEED_USERS) {
      const hash = await bcrypt.hash(clave, 10);
      await pool.query(
        'INSERT INTO usuario (nombre, correo, clave_hash, rol) VALUES ($1, $2, $3, $4)',
        [nombre, correo, hash, rol]
      );
    }
    console.log('Usuarios demo creados');
  }
  for (const nombre of SEED_PROVIDERS) {
    await pool.query('INSERT INTO proveedor (nombre) VALUES ($1) ON CONFLICT (nombre) DO NOTHING', [nombre]);
  }
}

module.exports = { pool, withTransaction, migrateAndSeed };
