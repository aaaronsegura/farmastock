package cl.inacap.farmastock.data.remote.dto

import cl.inacap.farmastock.domain.model.PendingMovement
import cl.inacap.farmastock.domain.model.SyncVerdict
import cl.inacap.farmastock.domain.model.SyncVerdictStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Contrato de POST /movements/sync (ver docs/API_CONTRACT.md). Los lotes y productos viajan por clave natural. */
@Serializable
data class SyncRequestDto(@SerialName("movimientos") val movements: List<MovementSyncDto>)

@Serializable
data class MovementSyncDto(
    @SerialName("uuid_cliente") val uuid: String,
    @SerialName("tipo") val type: String,
    @SerialName("motivo") val reason: String,
    @SerialName("cantidad") val quantity: Int,
    @SerialName("fecha_hora") val timestamp: String,
    @SerialName("id_usuario_registra") val registeredById: Long,
    @SerialName("id_usuario_retira") val withdrawnById: Long? = null,
    @SerialName("observacion") val notes: String? = null,
    @SerialName("corrige_uuid") val correctsUuid: String? = null,
    @SerialName("lote") val lot: LotSyncDto,
    @SerialName("recepcion") val reception: ReceptionSyncDto? = null
)

@Serializable
data class LotSyncDto(
    @SerialName("numero_lote") val lotNumber: String,
    @SerialName("fecha_vencimiento") val expiryDate: String,
    @SerialName("precio_unitario") val unitPrice: Long,
    @SerialName("producto") val product: ProductSyncDto
)

@Serializable
data class ProductSyncDto(
    @SerialName("sku") val sku: String,
    @SerialName("nombre") val name: String,
    @SerialName("tipo") val type: String,
    @SerialName("codigo_barras") val barcode: String? = null,
    @SerialName("codigo_interno") val internalCode: String? = null,
    @SerialName("stock_minimo") val minStock: Int
)

@Serializable
data class ReceptionSyncDto(
    @SerialName("proveedor") val provider: String,
    @SerialName("n_documento") val documentNumber: String? = null
)

@Serializable
data class SyncResponseDto(@SerialName("resultados") val results: List<SyncResultDto>)

@Serializable
data class SyncResultDto(
    @SerialName("uuid_cliente") val uuid: String,
    /** OK | DUPLICADO | RECHAZADO */
    @SerialName("estado") val status: String,
    @SerialName("error") val error: String? = null
)

fun PendingMovement.toDto() = MovementSyncDto(
    uuid = uuid,
    type = type.name,
    reason = reason.name,
    quantity = quantity,
    timestamp = timestamp.toString(), // ISO-8601 en UTC, ej. 2026-11-13T14:03:11Z
    registeredById = registeredById,
    withdrawnById = withdrawnById,
    notes = notes,
    correctsUuid = correctsUuid,
    lot = LotSyncDto(
        lotNumber = lotNumber,
        expiryDate = expiryDate.toString(),
        unitPrice = unitPrice,
        product = ProductSyncDto(sku, productName, productType.name, barcode, internalCode, minStock)
    ),
    reception = providerName?.let { ReceptionSyncDto(it, documentNumber) }
)

fun SyncResultDto.toDomain() = SyncVerdict(
    uuid = uuid,
    status = when (status.uppercase()) {
        "OK" -> SyncVerdictStatus.OK
        "DUPLICADO", "DUPLICATE" -> SyncVerdictStatus.DUPLICATE
        else -> SyncVerdictStatus.REJECTED
    },
    error = error
)
