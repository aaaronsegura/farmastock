# Decisiones de diseño – Fase 1

| Tema | Decisión | Por qué |
|---|---|---|
| Proyecto | Nuevo, JumboTrack solo como referencia | JumboTrack no tiene Room, Domain ni Material 3 |
| DI | Hilt | Reemplaza 6 ViewModelFactory manuales |
| Red | Retrofit + kotlinx.serialization | Pedido en el prompt; HTTPS sin excepciones |
| Sesión | EncryptedSharedPreferences, abre sin internet | HU-13 / RNF-08 |
| Ids | Autogenerados en local; claves naturales para sincronizar (`sku`, `numero_lote`, `uuid_cliente`) | Evita choques de ids entre dispositivos offline |
| Tablas/columnas | Nombres en español como en la Figura 7 | Coherencia con el informe |
| Rol | Columna `rol` (enum) en `usuario`, sin tabla ROL | 3 roles fijos |
| Clave de usuario | No se guarda en el dispositivo | Solo el hash vive en el servidor |
| Cola offline | La tabla `movimiento` con `estado_sync` | Una sola fuente, sin duplicar datos |
| Stock >= 0 | `UPDATE … WHERE stock_actual >= qty` dentro de una transacción | Room no soporta CHECK |
| Código interno CENABAST | `INT-` + 8 caracteres de un UUID (Fase 3) | Un contador secuencial chocaría entre dispositivos offline |

## Fase 2

| Tema | Decisión | Por qué |
|---|---|---|
| Esquema Room | Sin cambios (versión 1), solo DAOs nuevos | No requiere migración ni desinstalar la app |
| Proveedores | Se siembran al abrir Entradas (`INSERT IGNORE`) | Funciona aunque la base ya exista |
| Carga inicial | Importación CSV (coma o punto y coma) | El dossier es una tabla: se exporta a CSV desde Excel |
| CSV sin código de barras | Se genera código interno `INT-XXXXXXXX` | El producto queda escaneable; el código real se asocia después |
| Reimportar CSV | Actualiza por SKU; celdas vacías no pisan datos | Se puede volver a cargar sin perder stock mínimo |
| Recepción | Cabecera + lotes + movimientos en una transacción | Todo o nada |
| Lote repetido | Suma stock si el vencimiento coincide; si no, se rechaza | Un lote tiene un solo vencimiento |
| Vencimiento | No se acepta una fecha pasada (hoy sí) | Evita ingresar mercadería ya vencida por error |
| Código de barras | Solo dígitos, 8 a 14 | EAN-8, UPC-12, EAN-13 y GTIN-14 |
| Alerta visual | Stock <= mínimo (si mínimo > 0) se pinta en rojo | Anticipo de las alertas del Sprint 4 |

## Fase 3

| Tema | Decisión | Por qué |
|---|---|---|
| Escáner | CameraX + ML Kit (modelo empaquetado), diálogo a pantalla completa reutilizable | Funciona sin internet y se usa igual en Entradas, Salidas, Stock y Producto |
| Formatos de código | EAN-13, EAN-8, UPC-A/E, Code128, Code39 | EAN/UPC para medicamentos; Code128 para los códigos internos impresos |
| Rendimiento del escáner | Un solo cliente ML Kit, anti-rebote de 2 s, cámara liberada al cerrar | JumboTrack creaba un cliente por cuadro y nunca lo cerraba |
| Código no registrado | Ofrece "Crear producto con este código" | Flujo CENABAST: el escaneo no encuentra el producto y se da de alta con ese código |
| Salida automática | FEFO: sale primero el lote que vence antes; puede repartirse en varios lotes | Reduce mermas por vencimiento |
| Lotes vencidos | Nunca se dispensan; solo salen con "Merma por vencimiento" | Seguridad sanitaria |
| Motivos que exigen elegir lote | Retiro alerta ISP, merma, devolución a proveedor | Se actúa sobre un lote específico (BPMN 3) |
| Quién retira | Se elige entre los usuarios activos guardados en Room | HU-03; funciona sin conexión una vez descargado el directorio |
| Directorio de usuarios | `GET /users?activo=true` al abrir Salidas; sin red se usa lo guardado | Ver docs/API_CONTRACT.md |
| Stock bajo el mínimo | Tras una salida se avisa en pantalla | Anticipa las alertas del Sprint 4 |
| Vencimiento "pronto" | 90 días (constante, pasará a PARAMETRO en el Sprint 4) | Coincide con el valor por defecto acordado |
| Trazabilidad | Búsqueda parcial por número de lote + historial con quién registró y quién retiró | RF-08, RF-14, HU-12 |

## Fase 4 (final)

| Tema | Decisión | Por qué |
|---|---|---|
| Tema visual | Solo claro: fondo blanco, primario celeste (#0277BD), formas redondeadas | Pedido del cliente; más amigable y consistente en farmacia (luz alta) |
| Inicio | Saludo, chips de estado (alertas, pendientes de sync) y grilla 2 columnas con ícono por función | Menos texto, acceso directo |
| Alertas | Se calculan en vivo (`computeAlerts`) desde stock y lotes; no se guardan hasta ser atendidas | Siempre reflejan la realidad y no hay que mantenerlas sincronizadas |
| Alerta atendida | Se guarda en `alerta` (ATENDIDA) y se borra sola cuando la condición se resuelve | Si el problema reaparece, vuelve a avisar |
| Vencimiento | Umbral configurable (15–365 días) en `parametro`; por defecto 90 | Cierra la deuda de la Fase 3 |
| Notificaciones | Canal local + revisión diaria 08:00 (WorkManager) y observador en vivo | Sin servidor push; funciona offline |
| Sincronización | Cola = tabla `movimiento`; lotes de 50; WorkManager con red + reintento exponencial; se dispara al registrar | Offline-first, idempotente por `uuid_cliente` |
| Rechazo del servidor | Marca FAILED y se corrige con un movimiento inverso `CORRECCION` (`corrige_uuid`) | RF-04: nada se edita ni se borra |
| Base de datos | Versión 2 con migración 1→2 (`corrige_uuid`) | No pierde datos de instalaciones previas |
| Alternativas | Local, N:M entre productos, con stock visible; se ofrece desde una alerta de quiebre | CU-09 |
| Informes | Inventario, por vencer y movimientos; PDF (PdfDocument) y Excel (.xlsx propio sin librerías) | Sin dependencias pesadas; se comparte por FileProvider |
| Usuarios | Solo administración: listar, crear, activar/desactivar; no puede desactivarse a sí mismo | CU-10 |
| Backend demo | En debug, `Fake*RemoteDataSource` en memoria; en release, Retrofit real con HTTPS | Se puede probar sin servidor |

## Fase 5 (despliegue)

| Tema | Decisión | Por qué |
|---|---|---|
| Backend | Node.js 22 + Express + PostgreSQL (`/backend`) | Contrato pequeño (5 rutas); Render lo despliega sin Dockerfile |
| Hosting | Render, plan gratis, definido en `render.yaml` (Blueprint) | API + base en un paso; HTTPS incluido (RNF-05) |
| Autenticación | JWT (12 h) + bcrypt; el usuario se revisa en cada request | Desactivar a alguien corta su acceso de inmediato |
| Sincronización | Una transacción por movimiento, `uuid_cliente` UNIQUE, `UPDATE … WHERE stock_actual >= cantidad` | Idempotente y sin stock negativo, igual que en Room |
| Correcciones | Se guardan con `aplica_stock = false` | Quedan en el historial sin alterar el stock (RF-04) |
| URL de la API | `farmastock.apiUrl` en `gradle.properties` | Se cambia sin tocar código |
| Debug | Usa la API real por defecto; `farmastock.fakeBackend=true` vuelve al simulado | El APK que se comparte funciona contra el servidor |
| Timeouts | 60 s | El plan gratis tarda ~1 min en despertar |
