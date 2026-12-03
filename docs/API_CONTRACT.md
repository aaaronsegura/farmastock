# FarmaStock – Contrato de API REST (borrador para alinear con backend)

Base: `https://<host>/` · JSON UTF-8 · HTTPS obligatorio (RNF-05) · `Authorization: Bearer <token>` salvo en login.
Los permisos por rol se validan **en el servidor**; la app solo oculta opciones.

## Sprint 1 – Autenticación
`POST /auth/login`
```json
// request
{ "correo": "bodega@farmaciax.cl", "clave": "********" }
// 200
{ "token": "…", "usuario": { "id": 3, "nombre": "…", "correo": "…", "rol": "BODEGUERO" } }
// 401 → credenciales incorrectas
```
`rol` ∈ `ADMINISTRADOR | QUIMICO_FARMACEUTICO | BODEGUERO`

## Sprint 3 – Directorio de usuarios (usado por la app)
`GET /users?activo=true` → usuarios activos para elegir "quién retira" (la app los guarda en Room)
```json
[ { "id": 2, "nombre": "…", "correo": "…", "rol": "QUIMICO_FARMACEUTICO" } ]
```
Solo requiere token válido; no devuelve claves ni hashes.

## Por definir con el backend
- `GET /products`, `POST /products`, `GET /providers` (catálogo central; hoy la app trabaja con su base local).

## Sprint 4 – Sincronización idempotente (RNF-08)
`POST /movements/sync`
```json
{
  "movimientos": [
    {
      "uuid_cliente": "7c9e…",
      "tipo": "ENTRADA",
      "motivo": "RECEPCION_PROVEEDOR",
      "cantidad": 10,
      "fecha_hora": "2026-10-20T14:03:11Z",
      "id_usuario_registra": 3,
      "id_usuario_retira": null,
      "lote": { "sku": "SKU-1", "numero_lote": "L-001", "fecha_vencimiento": "2027-06-30", "precio_unitario": 1500 },
      "recepcion": { "proveedor": "MEDIVEN", "n_documento": "GD-123" }
    }
  ]
}
// 200 → un resultado por uuid
{ "resultados": [ { "uuid_cliente": "7c9e…", "estado": "OK | DUPLICADO | RECHAZADO", "error": null } ] }
```
Reglas del servidor: `uuid_cliente` único → reenvíos devuelven `DUPLICADO` sin volver a aplicar; la salida que dejaría
stock negativo se marca `RECHAZADO` (la app la pasa a `FAILED` y se corrige con un movimiento inverso).
Los lotes creados sin conexión se identifican por clave natural (`sku` + `numero_lote`), no por id local.

## Fase 4 – Usuarios y sincronización (detalle final)

- `GET /users` (sin filtro) devuelve todos con `activo`; `GET /users?activo=true` solo activos.
- `POST /users` `{nombre, email, password, rol}` → 201 con el usuario; 409 si el email existe; 403 si no es administrador.
- `PATCH /users/{id}` `{activo}` → usuario actualizado.
- `POST /movements/sync` con `{movimientos:[...]}`; cada movimiento lleva `uuid_cliente` y el lote/producto por claves naturales (`sku`, `numero_lote`). Respuesta por movimiento: `OK`, `DUPLICADO` (ya aplicado, se da por sincronizado) o `RECHAZADO` con `error`.
- `corrige_uuid`: el movimiento anula uno que el servidor rechazó; el servidor lo acepta sin modificar stock.
- Alternativas terapéuticas: solo locales en esta versión.

## Implementación (backend/)

- `GET /health` → `{ ok, db }` (sin token; health check de Render).
- `GET /stock` → productos con lotes y stock en el servidor (con token).
- `GET /movements?limit=50` → últimos movimientos con quién registró y quién retiró (con token).
- Creación de usuario: el cuerpo usa los mismos nombres que la app: `{ nombre, correo, clave, rol }`.
