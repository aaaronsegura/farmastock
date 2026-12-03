# FarmaStock – Datos y guion para la presentación

Los datos se cargan **en un solo celular** (el que se usa para presentar). La app guarda el inventario en el
teléfono (Room) y envía los movimientos a Render al sincronizar. Para cambiar de rol: cerrar sesión e ingresar
con otro usuario.

| Rol | Correo | Clave | Qué puede hacer |
|---|---|---|---|
| Bodeguero | bodega@farmaciax.cl | Bodega123 | Productos, entradas, salidas, stock, lotes |
| Químico farmacéutico | qf@farmaciax.cl | Quimico123 | Stock, lotes, alertas, alternativas, productos |
| Administrador | admin@farmaciax.cl | Admin123 | Alertas, informes, usuarios |

## Paso 1 – Catálogo (bodeguero)

1. Pasar `catalogo_demo.csv` al celular (Drive o WhatsApp como documento).
2. **Productos → Importar CSV** → elegir el archivo. Resultado esperado: 23 creados, 0 errores.
   Los 2 productos CENABAST quedan con un código interno `INT-…` (RF-09).

## Paso 2 – Recepciones (bodeguero, menú Entradas)

Fechas pensadas para el 3 de diciembre de 2026. Los lotes que vencen antes de 90 días generan alerta.

| Proveedor / documento | Producto | Lote | Vencimiento | Cantidad | Precio unit. |
|---|---|---|---|---|---|
| MEDIVEN / GD-1001 | Paracetamol 500 mg | P2611 | 31-05-2028 | 60 | 450 |
| | Ibuprofeno 400 mg | I2609 | 30-11-2027 | 40 | 650 |
| | Losartán 50 mg | LO2605 | 31-08-2027 | 50 | 890 |
| | Omeprazol 20 mg | OM2612 | 31-01-2028 | 30 | 790 |
| PROVEFARMA / GD-2045 | Amoxicilina 500 mg | AM2610 | **15-02-2027** ⚠ | 20 | 1200 |
| | Metformina 850 mg | ME2608 | 31-03-2028 | 40 | 520 |
| | Loratadina 10 mg | LR2611 | **20-01-2027** ⚠ | 15 | 380 |
| | Ibuprofeno 400 mg (2º lote) | I2701 | 30-09-2028 | 30 | 650 |
| | Famotidina 20 mg | FA2610 | 31-01-2028 | 25 | 560 |
| ÑUÑOA / FAC-3310 | Tapsin Día | TP2607 | 30-09-2027 | 24 | 2490 |
| | Aspirina 500 mg | AS2604 | 30-04-2028 | 20 | 1990 |
| | Clonazepam 2 mg | CZ2609 | 29-02-2028 | 10 | 1450 |
| CENABAST / GD-C778 | Paracetamol CENABAST | C2610 | 31-12-2027 | 100 | 120 |
| | Losartán CENABAST | C2611 | 30-06-2028 | 80 | 150 |

⚠ = vence en menos de 90 días → alerta de vencimiento (RF-07).
**Ranitidina no se ingresa a propósito**: queda en quiebre de stock (stock 0) para mostrar la alternativa terapéutica.

## Paso 3 – Salidas (bodeguero, menú Salidas)

| Producto | Cantidad | Motivo | Retira | Qué demuestra |
|---|---|---|---|---|
| Paracetamol 500 mg | 6 | Venta libre | Químico Demo | Salida normal con trazabilidad (RF-04, HU-03) |
| Ibuprofeno 400 mg | 45 | Venta libre | Químico Demo | FEFO: saca 40 del lote I2609 y 5 del I2701 |
| Clonazepam 2 mg | 2 | Receta retenida | Químico Demo | Motivos de receta |
| Loratadina 10 mg | 10 | Venta libre | Químico Demo | Queda en 5 < mínimo 15 → alerta de stock mínimo (RF-06) |
| Losartán 50 mg, lote LO2605 | 5 | Retiro alerta ISP | Bodeguero Demo | Retiro por lote específico |

Luego: **Sincronizar** → todos deben quedar sincronizados. En Render (Logs) aparece `sync … {"OK":…}`.

## Paso 4 – Químico farmacéutico

1. **Alertas**: debe haber vencimiento (Amoxicilina, Loratadina), stock mínimo (Loratadina) y quiebre (Ranitidina).
2. **Alternativas**: asociar Ranitidina → Famotidina (RF-11) y abrirla desde la alerta de quiebre.
3. **Trazabilidad**: buscar el lote `LO2605` → historial con quién registró y quién retiró (RF-08, RF-14).

## Paso 5 – Administrador

1. **Informes**: exportar inventario valorizado en PDF y Excel (RF-13).
2. **Usuarios**: crear un usuario por integrante (Aaron, Francisco, Lesly) y desactivar uno (RF-12).

## Paso 6 – Modo sin conexión (RNF-08), en vivo

1. Activar **modo avión**.
2. Registrar una salida: Omeprazol, 3 unidades, venta libre → queda **pendiente**.
3. Quitar modo avión → **Sincronizar** → pasa a sincronizado.
4. Mostrar el log de Render con el `POST /movements/sync -> 200`.

## Antes de presentar

- Abrir `https://farmastock-api.onrender.com/health` 2 minutos antes (el plan gratis se duerme).
- Hacer los pasos 1 a 5 **el día anterior**; en la presentación mostrar el resultado y hacer en vivo
  una entrada, una salida y el paso 6.
