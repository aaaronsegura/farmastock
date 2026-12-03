package cl.inacap.farmastock.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import cl.inacap.farmastock.data.local.FarmaStockDatabase
import cl.inacap.farmastock.data.local.dao.LotDao
import cl.inacap.farmastock.data.local.dao.MovementDao
import cl.inacap.farmastock.data.local.dao.ProductDao
import cl.inacap.farmastock.data.local.dao.StockDao
import cl.inacap.farmastock.data.local.entity.MovementEntity
import cl.inacap.farmastock.data.local.mapper.toDomain
import cl.inacap.farmastock.domain.error.InsufficientStockException
import cl.inacap.farmastock.domain.error.LotNotFoundException
import cl.inacap.farmastock.domain.model.Allocation
import cl.inacap.farmastock.domain.model.ExitError
import cl.inacap.farmastock.domain.model.Lot
import cl.inacap.farmastock.domain.model.LotInfo
import cl.inacap.farmastock.domain.model.MovementDetail
import cl.inacap.farmastock.domain.model.MovementReason
import cl.inacap.farmastock.domain.model.MovementType
import cl.inacap.farmastock.domain.model.RegisterExitResult
import cl.inacap.farmastock.domain.repository.StockRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StockRepositoryImpl @Inject constructor(
    private val db: FarmaStockDatabase,
    private val lotDao: LotDao,
    private val productDao: ProductDao,
    private val movementDao: MovementDao,
    private val stockDao: StockDao
) : StockRepository {

    override fun observeLots(productId: Long): Flow<List<Lot>> =
        lotDao.observeByProduct(productId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getLots(productId: Long): List<Lot> =
        lotDao.getByProduct(productId).map { it.toDomain() }

    override fun searchLots(query: String): Flow<List<LotInfo>> =
        if (query.isBlank()) flowOf(emptyList())
        else lotDao.searchByLotNumber(query).map { rows -> rows.map { it.toDomain() } }

    override fun observeLot(lotId: Long): Flow<LotInfo?> =
        lotDao.observeWithProduct(lotId).map { it?.toDomain() }

    override fun observeLotHistory(lotId: Long): Flow<List<MovementDetail>> =
        movementDao.observeDetailsByLot(lotId).map { rows -> rows.map { it.toDomain() } }

    /** Cada salida nace con su uuid_cliente (cola offline). Si una falla, se revierten todas. */
    override suspend fun registerExit(
        productId: Long,
        allocations: List<Allocation>,
        reason: MovementReason,
        registeredById: Long,
        withdrawnById: Long,
        notes: String?
    ): RegisterExitResult =
        try {
            val now = Instant.now()
            db.withTransaction {
                allocations.forEach { allocation ->
                    stockDao.applyMovement(
                        MovementEntity(
                            clientUuid = UUID.randomUUID().toString(),
                            lotId = allocation.lotId,
                            type = MovementType.SALIDA,
                            reason = reason,
                            quantity = allocation.quantity,
                            timestamp = now,
                            registeredById = registeredById,
                            withdrawnById = withdrawnById,
                            notes = notes
                        )
                    )
                }
            }
            val remaining = lotDao.getTotalStock(productId)
            val minimum = productDao.getById(productId)?.minStock ?: 0
            RegisterExitResult.Success(
                movementCount = allocations.size,
                remainingStock = remaining,
                belowMinimum = minimum > 0 && remaining <= minimum
            )
        } catch (e: InsufficientStockException) {
            RegisterExitResult.Failure(ExitError.INSUFFICIENT_STOCK, e.available)
        } catch (e: LotNotFoundException) {
            RegisterExitResult.Failure(ExitError.LOT_NOT_FOUND)
        } catch (e: SQLiteConstraintException) {
            RegisterExitResult.Failure(ExitError.STORAGE_ERROR)
        }
}
