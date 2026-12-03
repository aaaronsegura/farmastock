package cl.inacap.farmastock.domain.model

import java.time.LocalDate

/** Salidas que dispensan producto: salen por FEFO y nunca de un lote vencido. */
val DISPENSING_REASONS = setOf(
    MovementReason.VENTA_LIBRE,
    MovementReason.RECETA_SIMPLE,
    MovementReason.RECETA_RETENIDA,
    MovementReason.RECETA_CHEQUE
)

/** Motivos que el usuario puede elegir en una salida. Los no dispensables exigen elegir el lote. */
val EXIT_REASONS = listOf(
    MovementReason.VENTA_LIBRE,
    MovementReason.RECETA_SIMPLE,
    MovementReason.RECETA_RETENIDA,
    MovementReason.RECETA_CHEQUE,
    MovementReason.RETIRO_ALERTA_ISP,
    MovementReason.MERMA_VENCIMIENTO,
    MovementReason.DEVOLUCION_PROVEEDOR
)

data class Allocation(val lotId: Long, val lotNumber: String, val quantity: Int)

/**
 * FEFO (first expired, first out): sale primero el lote que vence antes. Los lotes vencidos o sin stock se omiten.
 * Devuelve null si el stock dispensable no alcanza. Un pedido puede repartirse en varios lotes.
 */
fun planAllocation(lots: List<Lot>, quantity: Int, today: LocalDate): List<Allocation>? {
    if (quantity <= 0) return null
    var remaining = quantity
    val plan = mutableListOf<Allocation>()
    for (lot in dispensableLots(lots, today)) {
        if (remaining == 0) break
        val take = minOf(remaining, lot.stock)
        plan += Allocation(lot.id, lot.lotNumber, take)
        remaining -= take
    }
    return if (remaining == 0) plan else null
}

fun dispensableLots(lots: List<Lot>, today: LocalDate): List<Lot> =
    lots.filter { it.stock > 0 && !it.expiryDate.isBefore(today) }.sortedBy { it.expiryDate }

data class NewExit(
    val productId: Long?,
    val quantity: Int?,
    val reason: MovementReason,
    val withdrawnById: Long?,
    /** null = automático (FEFO). */
    val lotId: Long?,
    val notes: String? = null
)

enum class ExitError {
    NOT_AUTHENTICATED, PRODUCT_REQUIRED, QUANTITY_INVALID, WITHDRAWER_REQUIRED, REASON_INVALID,
    LOT_REQUIRED, LOT_NOT_FOUND, EXPIRED_LOT, INSUFFICIENT_STOCK, STORAGE_ERROR
}

sealed interface RegisterExitResult {
    data class Success(val movementCount: Int, val remainingStock: Int, val belowMinimum: Boolean) : RegisterExitResult
    data class Failure(val error: ExitError, val available: Int? = null) : RegisterExitResult
}

enum class ExpiryStatus { EXPIRED, SOON, OK }

fun expiryStatus(expiry: LocalDate, today: LocalDate, warnDays: Long = 90): ExpiryStatus = when {
    expiry.isBefore(today) -> ExpiryStatus.EXPIRED
    !expiry.isAfter(today.plusDays(warnDays)) -> ExpiryStatus.SOON
    else -> ExpiryStatus.OK
}
