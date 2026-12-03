package cl.inacap.farmastock.data.repository

import androidx.room.withTransaction
import cl.inacap.farmastock.data.local.FarmaStockDatabase
import cl.inacap.farmastock.data.local.dao.MovementDao
import cl.inacap.farmastock.data.local.dao.StockDao
import cl.inacap.farmastock.data.local.entity.MovementEntity
import cl.inacap.farmastock.data.local.mapper.toDomain
import cl.inacap.farmastock.domain.error.InsufficientStockException
import cl.inacap.farmastock.domain.error.LotNotFoundException
import cl.inacap.farmastock.domain.model.CorrectionResult
import cl.inacap.farmastock.domain.model.FailedMovement
import cl.inacap.farmastock.domain.model.MovementReason
import cl.inacap.farmastock.domain.model.MovementType
import cl.inacap.farmastock.domain.model.PendingMovement
import cl.inacap.farmastock.domain.model.SyncStatus
import cl.inacap.farmastock.domain.repository.PendingMovementsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PendingMovementsStoreImpl @Inject constructor(
    private val db: FarmaStockDatabase,
    private val movementDao: MovementDao,
    private val stockDao: StockDao
) : PendingMovementsStore {

    override suspend fun pending(limit: Int): List<PendingMovement> =
        movementDao.getPendingWithLot(limit).map { it.toDomain() }

    override suspend fun markSynced(uuids: List<String>) = movementDao.markSynced(uuids, Instant.now())

    override suspend fun markRejected(uuid: String, error: String) = movementDao.markFailed(uuid, error)

    override fun observePendingCount(): Flow<Int> = movementDao.observePendingCount()

    override fun observeFailed(): Flow<List<FailedMovement>> =
        movementDao.observeFailed().map { rows -> rows.map { it.toDomain() } }

    /**
     * El servidor nunca aplicó el original, así que la corrección viaja con `corrige_uuid` y el servidor la
     * acepta sin tocar su stock. Localmente deshace el efecto del original (en una sola transacción).
     */
    override suspend fun correct(uuid: String, userId: Long): CorrectionResult =
        try {
            db.withTransaction {
                val original = movementDao.findByUuid(uuid)
                    ?.takeIf { it.syncStatus == SyncStatus.FAILED }
                    ?: return@withTransaction CorrectionResult.NOT_FOUND
                stockDao.applyMovement(
                    MovementEntity(
                        clientUuid = UUID.randomUUID().toString(),
                        lotId = original.lotId,
                        type = if (original.type == MovementType.ENTRADA) MovementType.SALIDA else MovementType.ENTRADA,
                        reason = MovementReason.CORRECCION,
                        quantity = original.quantity,
                        timestamp = Instant.now(),
                        registeredById = userId,
                        notes = "Corrección de movimiento rechazado por el servidor",
                        correctsUuid = original.clientUuid
                    )
                )
                CorrectionResult.SUCCESS
            }
        } catch (e: InsufficientStockException) {
            // Una entrada rechazada ya no se puede deshacer porque ese stock se usó después.
            CorrectionResult.INSUFFICIENT_STOCK
        } catch (e: LotNotFoundException) {
            CorrectionResult.NOT_FOUND
        }
}
