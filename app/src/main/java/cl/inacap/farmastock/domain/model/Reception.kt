package cl.inacap.farmastock.domain.model

import java.time.LocalDate

data class NewReceptionLine(
    val productId: Long,
    val lotNumber: String,
    val expiryDate: LocalDate,
    val quantity: Int,
    val unitPrice: Long
)

data class NewReception(
    val providerId: Long?,
    val documentNumber: String?,
    val lines: List<NewReceptionLine>
)

enum class ReceptionError {
    NOT_AUTHENTICATED, NO_PROVIDER, NO_LINES,
    PRODUCT_REQUIRED, LOT_REQUIRED, EXPIRY_REQUIRED, EXPIRY_PAST,
    QUANTITY_INVALID, PRICE_INVALID,
    PRODUCT_NOT_FOUND, LOT_EXPIRY_MISMATCH, STORAGE_ERROR
}

sealed interface RegisterReceptionResult {
    data class Success(val receptionId: Long, val lineCount: Int) : RegisterReceptionResult
    data class Failure(val error: ReceptionError, val detail: String? = null) : RegisterReceptionResult
}

/** Regla de RF-03: lote obligatorio, vencimiento futuro, cantidad > 0, precio >= 0. */
fun validateReceptionLine(
    productId: Long?,
    lotNumber: String,
    expiry: LocalDate?,
    quantity: Int?,
    unitPrice: Long?,
    today: LocalDate
): ReceptionError? = when {
    productId == null -> ReceptionError.PRODUCT_REQUIRED
    lotNumber.isBlank() -> ReceptionError.LOT_REQUIRED
    expiry == null -> ReceptionError.EXPIRY_REQUIRED
    expiry.isBefore(today) -> ReceptionError.EXPIRY_PAST
    quantity == null || quantity <= 0 -> ReceptionError.QUANTITY_INVALID
    unitPrice == null || unitPrice < 0 -> ReceptionError.PRICE_INVALID
    else -> null
}
