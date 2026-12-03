package cl.inacap.farmastock.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import cl.inacap.farmastock.data.local.entity.MovementEntity
import cl.inacap.farmastock.domain.model.ProductType
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

data class MovementRow(
    @Embedded val movement: MovementEntity,
    @ColumnInfo(name = "registra_nombre") val registeredByName: String?,
    @ColumnInfo(name = "retira_nombre") val withdrawnByName: String?
)

/** Movimiento + datos naturales del lote/producto/recepción: lo que necesita el servidor para aplicarlo. */
data class PendingMovementRow(
    @Embedded val movement: MovementEntity,
    @ColumnInfo(name = "sku") val sku: String,
    @ColumnInfo(name = "producto_nombre") val productName: String,
    @ColumnInfo(name = "producto_tipo") val productType: ProductType,
    @ColumnInfo(name = "producto_barras") val barcode: String?,
    @ColumnInfo(name = "producto_interno") val internalCode: String?,
    @ColumnInfo(name = "producto_minimo") val minStock: Int,
    @ColumnInfo(name = "numero_lote") val lotNumber: String,
    @ColumnInfo(name = "lote_vencimiento") val expiryDate: LocalDate,
    @ColumnInfo(name = "lote_precio") val unitPrice: Long,
    @ColumnInfo(name = "proveedor") val providerName: String?,
    @ColumnInfo(name = "n_documento") val documentNumber: String?
)

data class FailedMovementRow(
    @Embedded val movement: MovementEntity,
    @ColumnInfo(name = "producto_nombre") val productName: String,
    @ColumnInfo(name = "numero_lote") val lotNumber: String
)

data class ReportMovementRow(
    @Embedded val movement: MovementEntity,
    @ColumnInfo(name = "producto_nombre") val productName: String,
    @ColumnInfo(name = "numero_lote") val lotNumber: String,
    @ColumnInfo(name = "registra_nombre") val registeredByName: String?,
    @ColumnInfo(name = "retira_nombre") val withdrawnByName: String?
)

/** Lectura y estado de sincronización. Las inserciones pasan por [StockDao.applyMovement]. */
@Dao
interface MovementDao {
    /** Historial completo por número de lote, entradas y salidas (RF-14). */
    @Query(
        """
        SELECT m.* FROM movimiento m
        INNER JOIN lote l ON l.id_lote = m.id_lote
        WHERE l.numero_lote = :lotNumber
        ORDER BY m.fecha_hora DESC
        """
    )
    fun observeHistoryByLotNumber(lotNumber: String): Flow<List<MovementEntity>>

    @Query("SELECT * FROM movimiento WHERE id_lote = :lotId ORDER BY fecha_hora DESC")
    fun observeByLot(lotId: Long): Flow<List<MovementEntity>>

    /** Historial de un lote con los nombres de quien registra y quien retira (RF-14). */
    @Query(
        """
        SELECT m.*, ur.nombre AS registra_nombre, uw.nombre AS retira_nombre
        FROM movimiento m
        LEFT JOIN usuario ur ON ur.id_usuario = m.id_usuario_registra
        LEFT JOIN usuario uw ON uw.id_usuario = m.id_usuario_retira
        WHERE m.id_lote = :lotId
        ORDER BY m.fecha_hora DESC, m.id_movimiento DESC
        """
    )
    fun observeDetailsByLot(lotId: Long): Flow<List<MovementRow>>

    // ---- Cola de sincronización ----
    @Query("SELECT * FROM movimiento WHERE estado_sync = 'PENDING' ORDER BY fecha_hora ASC LIMIT :limit")
    suspend fun getPending(limit: Int): List<MovementEntity>

    @Query(
        """
        SELECT m.*, p.sku AS sku, p.nombre AS producto_nombre, p.tipo AS producto_tipo,
               p.codigo_barras AS producto_barras, p.codigo_interno AS producto_interno,
               p.stock_minimo AS producto_minimo,
               l.numero_lote AS numero_lote, l.fecha_vencimiento AS lote_vencimiento, l.precio_unitario AS lote_precio,
               pv.nombre AS proveedor, r.n_documento AS n_documento
        FROM movimiento m
        JOIN lote l ON l.id_lote = m.id_lote
        JOIN producto p ON p.id_producto = l.id_producto
        LEFT JOIN recepcion r ON r.id_recepcion = m.id_recepcion
        LEFT JOIN proveedor pv ON pv.id_proveedor = r.id_proveedor
        WHERE m.estado_sync = 'PENDING'
        ORDER BY m.fecha_hora ASC, m.id_movimiento ASC
        LIMIT :limit
        """
    )
    suspend fun getPendingWithLot(limit: Int): List<PendingMovementRow>

    @Query("SELECT COUNT(*) FROM movimiento WHERE estado_sync = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM movimiento WHERE uuid_cliente = :uuid LIMIT 1")
    suspend fun findByUuid(uuid: String): MovementEntity?

    /** Rechazados por el servidor que todavía no tienen un movimiento de corrección. */
    @Query(
        """
        SELECT m.*, p.nombre AS producto_nombre, l.numero_lote AS numero_lote
        FROM movimiento m
        JOIN lote l ON l.id_lote = m.id_lote
        JOIN producto p ON p.id_producto = l.id_producto
        WHERE m.estado_sync = 'FAILED'
          AND m.uuid_cliente NOT IN (SELECT corrige_uuid FROM movimiento WHERE corrige_uuid IS NOT NULL)
        ORDER BY m.fecha_hora DESC
        """
    )
    fun observeFailed(): Flow<List<FailedMovementRow>>

    @Query(
        "UPDATE movimiento SET estado_sync = 'SYNCED', fecha_hora_sync = :at, error_sync = NULL " +
            "WHERE uuid_cliente IN (:uuids)"
    )
    suspend fun markSynced(uuids: List<String>, at: Instant)

    @Query("UPDATE movimiento SET estado_sync = 'FAILED', error_sync = :error WHERE uuid_cliente = :uuid")
    suspend fun markFailed(uuid: String, error: String)

    // ---- Informes ----
    @Query(
        """
        SELECT m.*, p.nombre AS producto_nombre, l.numero_lote AS numero_lote,
               ur.nombre AS registra_nombre, uw.nombre AS retira_nombre
        FROM movimiento m
        JOIN lote l ON l.id_lote = m.id_lote
        JOIN producto p ON p.id_producto = l.id_producto
        LEFT JOIN usuario ur ON ur.id_usuario = m.id_usuario_registra
        LEFT JOIN usuario uw ON uw.id_usuario = m.id_usuario_retira
        WHERE m.fecha_hora >= :since
        ORDER BY m.fecha_hora DESC, m.id_movimiento DESC
        """
    )
    suspend fun getForReport(since: Instant): List<ReportMovementRow>
}
