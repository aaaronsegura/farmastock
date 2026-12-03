const express = require('express');
const { pool, migrateAndSeed } = require('./db');
const usersRouter = require('./routes/users');
const movementsRouter = require('./routes/movements');

const app = express();
app.disable('x-powered-by');
app.set('trust proxy', 1); // Render termina HTTPS en su proxy
app.use(express.json({ limit: '1mb' }));

// Log de cada request (método, ruta, código y duración) para revisarlo en la pestaña Logs de Render.
// No se registran cuerpos ni tokens.
app.use((req, res, next) => {
  const start = Date.now();
  res.on('finish', () => {
    console.log(`${req.method} ${req.originalUrl} -> ${res.statusCode} (${Date.now() - start} ms)`);
  });
  next();
});

app.get('/', (req, res) => res.json({ servicio: 'FarmaStock API', version: '1.0.0' }));

// Render lo usa como health check; también sirve para "despertar" el servicio antes de la demo.
app.get('/health', async (req, res) => {
  try {
    await pool.query('SELECT 1');
    res.json({ ok: true, db: true });
  } catch {
    res.status(503).json({ ok: false, db: false });
  }
});

app.use(usersRouter);
app.use(movementsRouter);

app.use((req, res) => res.status(404).json({ error: 'Ruta no encontrada' }));

// JSON mal formado → 400; cualquier otro error → 500 sin detalles internos.
// eslint-disable-next-line no-unused-vars
app.use((err, req, res, next) => {
  if (err.type === 'entity.parse.failed') return res.status(400).json({ error: 'JSON inválido' });
  console.error(err);
  return res.status(500).json({ error: 'Error interno del servidor' });
});

const PORT = Number(process.env.PORT) || 3000;

if (require.main === module) {
  migrateAndSeed()
    .then(() => app.listen(PORT, () => console.log(`FarmaStock API escuchando en el puerto ${PORT}`)))
    .catch((err) => {
      console.error('No se pudo inicializar la base de datos', err);
      process.exit(1);
    });
}

module.exports = { app };
