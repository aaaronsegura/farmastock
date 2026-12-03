package cl.inacap.farmastock.domain.model

import java.time.Instant
import java.time.LocalDate

data class Product(
    val id: Long,
    val sku: String,
    val barcode: String?,
    /** Código interno para productos sin código estándar (CENABAST, RF-09). */
    val internalCode: String?,
    val name: String,
    val description: String?,
    val type: ProductType,
    val minStock: Int,
    val active: Boolean
)

data class Lot(
    val id: Long,
    val productId: Long,
    val lotNumber: String,
    val expiryDate: LocalDate,
    /** Precio unitario en pesos chilenos (sin decimales). */
    val unitPrice: Long,
    /** Siempre >= 0. */
    val stock: Int
)

data class Movement(
    val id: Long,
    /** UUID generado en el dispositivo: clave de idempotencia al sincronizar. */
    val clientUuid: String,
    val lotId: Long,
    val type: MovementType,
    val reason: MovementReason,
    val quantity: Int,
    val timestamp: Instant,
    val registeredById: Long,
    /** Quién retira el producto (solo salidas, RF-04). */
    val withdrawnById: Long?,
    val receptionId: Long?,
    val notes: String?,
    val syncStatus: SyncStatus
)
