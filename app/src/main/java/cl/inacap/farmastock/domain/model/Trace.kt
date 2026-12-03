package cl.inacap.farmastock.domain.model

data class LotInfo(val lot: Lot, val product: Product)

data class MovementDetail(
    val movement: Movement,
    val registeredByName: String?,
    val withdrawnByName: String?
)
