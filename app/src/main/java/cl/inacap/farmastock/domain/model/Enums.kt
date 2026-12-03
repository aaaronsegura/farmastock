package cl.inacap.farmastock.domain.model

/** Roles definidos en RF-12. Los permisos reales siempre se validan también en la API (RNF-05). */
enum class Role { ADMINISTRADOR, QUIMICO_FARMACEUTICO, BODEGUERO }

/** RF-10: clasificación del producto. */
enum class ProductType { BE, MARCA }

enum class MovementType { ENTRADA, SALIDA }

/** Motivos de movimiento (Tabla 11 del informe + entrada por recepción). */
enum class MovementReason {
    RECEPCION_PROVEEDOR,
    VENTA_LIBRE,
    RECETA_SIMPLE,
    RECETA_RETENIDA,
    RECETA_CHEQUE,
    RETIRO_ALERTA_ISP,
    MERMA_VENCIMIENTO,
    DEVOLUCION_PROVEEDOR,
    CORRECCION
}

/** Estado de sincronización de un movimiento en la cola local (RNF-08). */
enum class SyncStatus { PENDING, SYNCED, FAILED }

enum class AlertType { STOCK_MINIMO, QUIEBRE, VENCIMIENTO }

enum class AlertStatus { PENDIENTE, ATENDIDA }
