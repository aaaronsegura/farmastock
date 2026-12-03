package cl.inacap.farmastock.domain.model

import java.time.Instant
import java.time.LocalDate

/** Movimiento pendiente con los datos naturales (sku, lote) que el servidor necesita para aplicarlo sin ids locales. */
data class PendingMovement(
    val uuid: String,
    val type: MovementType,
    val reason: MovementReason,
    val quantity: Int,
    val timestamp: Instant,
    val registeredById: Long,
    val withdrawnById: Long?,
    val notes: String?,
    /** uuid del movimiento rechazado que esta corrección anula (el servidor nunca lo aplicó). */
    val correctsUuid: String?,
    val sku: String,
    val productName: String,
    val productType: ProductType,
    val barcode: String?,
    val internalCode: String?,
    val minStock: Int,
    val lotNumber: String,
    val expiryDate: LocalDate,
    val unitPrice: Long,
    val providerName: String?,
    val documentNumber: String?
)

enum class SyncVerdictStatus { OK, DUPLICATE, REJECTED }

data class SyncVerdict(val uuid: String, val status: SyncVerdictStatus, val error: String?)

class SyncRemoteException(val kind: Kind, message: String? = null) : Exception(message) {
    enum class Kind { NETWORK, AUTH, SERVER }
}

sealed interface SyncOutcome {
    data class Done(val synced: Int, val rejected: Int) : SyncOutcome
    data object NoSession : SyncOutcome
    /** Sin red o error del servidor: se reintenta más tarde. */
    data object Retry : SyncOutcome
    data object AuthError : SyncOutcome
}

/** Movimiento que el servidor rechazó y espera una corrección. */
data class FailedMovement(
    val uuid: String,
    val type: MovementType,
    val reason: MovementReason,
    val quantity: Int,
    val timestamp: Instant,
    val productName: String,
    val lotNumber: String,
    val error: String?
)

data class SyncOverview(val pending: Int, val failed: List<FailedMovement>)

enum class CorrectionResult { SUCCESS, NOT_FOUND, INSUFFICIENT_STOCK, NOT_AUTHENTICATED }
