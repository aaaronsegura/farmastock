-- Esquema FarmaStock (servidor). Idempotente: se ejecuta en cada arranque.
-- Nombres en español, coherentes con el modelo de datos del informe y con Room.

DO $$ BEGIN
  CREATE TYPE rol_usuario AS ENUM ('ADMINISTRADOR', 'QUIMICO_FARMACEUTICO', 'BODEGUERO');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

CREATE TABLE IF NOT EXISTS usuario (
  id          BIGSERIAL PRIMARY KEY,
  nombre      VARCHAR(120) NOT NULL,
  correo      VARCHAR(160) NOT NULL UNIQUE,
  clave_hash  VARCHAR(100) NOT NULL,
  rol         rol_usuario  NOT NULL,
  activo      BOOLEAN      NOT NULL DEFAULT TRUE,
  creado_en   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS proveedor (
  id      BIGSERIAL PRIMARY KEY,
  nombre  VARCHAR(120) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS producto (
  id              BIGSERIAL PRIMARY KEY,
  sku             VARCHAR(60)  NOT NULL UNIQUE,
  nombre          VARCHAR(200) NOT NULL,
  tipo            VARCHAR(10)  NOT NULL CHECK (tipo IN ('BE', 'MARCA')),
  codigo_barras   VARCHAR(14),
  codigo_interno  VARCHAR(20),
  stock_minimo    INTEGER      NOT NULL DEFAULT 0 CHECK (stock_minimo >= 0)
);

CREATE TABLE IF NOT EXISTS lote (
  id                 BIGSERIAL PRIMARY KEY,
  producto_id        BIGINT      NOT NULL REFERENCES producto(id),
  numero_lote        VARCHAR(60) NOT NULL,
  fecha_vencimiento  DATE        NOT NULL,
  precio_unitario    BIGINT      NOT NULL CHECK (precio_unitario >= 0),
  stock_actual       INTEGER     NOT NULL DEFAULT 0 CHECK (stock_actual >= 0),
  UNIQUE (producto_id, numero_lote)
);

CREATE TABLE IF NOT EXISTS movimiento (
  id                   BIGSERIAL PRIMARY KEY,
  uuid_cliente         VARCHAR(64) NOT NULL UNIQUE,
  tipo                 VARCHAR(10) NOT NULL CHECK (tipo IN ('ENTRADA', 'SALIDA')),
  motivo               VARCHAR(40) NOT NULL,
  cantidad             INTEGER     NOT NULL CHECK (cantidad > 0),
  fecha_hora           TIMESTAMPTZ NOT NULL,
  lote_id              BIGINT      NOT NULL REFERENCES lote(id),
  id_usuario_registra  BIGINT      NOT NULL REFERENCES usuario(id),
  id_usuario_retira    BIGINT      REFERENCES usuario(id),
  proveedor_id         BIGINT      REFERENCES proveedor(id),
  n_documento          VARCHAR(60),
  observacion          TEXT,
  corrige_uuid         VARCHAR(64),
  -- FALSE para correcciones: quedan registradas pero no modifican stock
  aplica_stock         BOOLEAN     NOT NULL DEFAULT TRUE,
  recibido_en          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_movimiento_lote ON movimiento(lote_id);
CREATE INDEX IF NOT EXISTS idx_lote_numero ON lote(numero_lote);
