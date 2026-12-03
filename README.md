# FarmaStock

App móvil de inventario para Farmacia X (Proyecto de Integración TIHI63, INACAP).

| Carpeta | Contenido |
|---|---|
| `app/` | App Android (Kotlin, Jetpack Compose, Room, Retrofit, Hilt) |
| `backend/` | API REST (Node.js + Express + PostgreSQL) según `docs/API_CONTRACT.md` |
| `render.yaml` | Despliegue en Render: API + base de datos |
| `docs/` | Contrato de API y decisiones de diseño |

## 1. Desplegar la API en Render

1. Entra a <https://dashboard.render.com> con tu cuenta de GitHub.
2. **New → Blueprint** → elige este repositorio → **Apply**.
   Render crea `farmastock-db` (PostgreSQL) y `farmastock-api` (web service).
3. Cuando termine, abre `https://<tu-servicio>.onrender.com/health`. Debe responder `{"ok":true,"db":true}`.
4. Si la URL no es `https://farmastock-api.onrender.com/` (Render agrega un sufijo si el nombre está ocupado),
   cámbiala en `gradle.properties` → `farmastock.apiUrl` (con `https://` y `/` al final).

Al primer arranque se crean las tablas, los proveedores y tres usuarios demo:

| Rol | Correo | Clave |
|---|---|---|
| Administrador | admin@farmaciax.cl | Admin123 |
| Químico farmacéutico | qf@farmaciax.cl | Quimico123 |
| Bodeguero | bodega@farmaciax.cl | Bodega123 |

Para usar otras claves, define `SEED_ADMIN_PASSWORD`, `SEED_QF_PASSWORD` y `SEED_BODEGA_PASSWORD`
en Render **antes** del primer despliegue.

### Limitaciones del plan gratis
- El servicio se duerme tras 15 min sin uso y tarda ~1 min en despertar: abre `/health` antes de la demo.
- La base gratis expira a los 30 días.

## 2. Generar el APK para compartir

1. Abre el proyecto en Android Studio y sincroniza Gradle.
2. **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
3. El archivo queda en `app/build/outputs/apk/debug/app-debug.apk`. Súbelo a Drive y comparte el enlace.
4. En el celular: abrir el APK y permitir "instalar apps de origen desconocido".

Para volver al backend simulado (sin servidor): `farmastock.fakeBackend=true` en `gradle.properties`.

## 3. Backend en local (opcional)

```bash
cd backend
npm ci
DATABASE_URL=postgres://usuario:clave@localhost:5432/farmastock JWT_SECRET=dev npm start
# Pruebas de integración (vacían la base indicada)
DATABASE_URL=postgres://usuario:clave@localhost:5432/farmastock_test npm test
```
