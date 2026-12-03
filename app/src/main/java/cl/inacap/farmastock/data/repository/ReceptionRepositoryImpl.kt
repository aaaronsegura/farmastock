package cl.inacap.farmastock.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import cl.inacap.farmastock.data.local.FarmaStockDatabase
import cl.inacap.farmastock.data.local.dao.LotDao
import cl.inacap.farmastock.data.local.dao.ProductDao
import cl.inacap.farmastock.data.local.dao.ProviderDao
import cl.inacap.farmastock.data.local.dao.ReceptionDao
import cl.inacap.farmastock.data.local.dao.StockDao
import cl.inacap.farmastock.data.local.entity.LotEntity
import cl.inacap.farmastock.data.local.entity.MovementEntity
import cl.inacap.farmastock.data.local.entity.ProviderEntity
import cl.inacap.farmastock.data.local.entity.ReceptionEntity
import cl.inacap.farmastock.data.local.mapper.toDomain
import cl.inacap.farmastock.domain.model.MovementReason
import cl.inacap.farmastock.domain.model.MovementType
import cl.inacap.farmastock.domain.model.NewReception
import cl.inacap.farmastock.domain.model.Provider
import cl.inacap.farmastock.domain.model.ReceptionError
import cl.inacap.farmastock.domain.model.RegisterReceptionResult
import cl.inacap.farmastock.domain.repository.ReceptionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private class ReceptionAbort(val error: ReceptionError, val detail: String? = null) : Exception()

@Singleton
class ReceptionRepositoryImpl @Inject constructor(
    private val db: FarmaStockDatabase,
    private val providerDao: ProviderDao,
    private val receptionDao: ReceptionDao,
    private val productDao: ProductDao,
    private val lotDao: LotDao,
    private val stockDao: StockDao
) : ReceptionRepository {

    override fun observeProviders(): Flow<List<Provider>> =
        providerDao.observeActive().map { list -> list.map { it.toDomain() } }

    override suspend fun ensureDefaultProviders() {
        providerDao.insertAllIgnore(DEFAULT_PROVIDERS.map { ProviderEntity(name = it) })
    }

    /**
     * Todo o nada: cabecera + lotes + movimientos van en UNA transacción. Si una línea falla
     * (producto inexistente, vencimiento distinto), no queda ningún cambio.
     * Cada movimiento nace con su uuid_cliente (cola offline, RNF-08).
     */
    override suspend fun register(reception: NewReception, userId: Long): RegisterReceptionResult =
        try {
            val now = Instant.now()
            val receptionId = db.withTransaction {
                val id = receptionDao.insert(
                    ReceptionEntity(
                        providerId = requireNotNull(reception.providerId),
                        userId = userId,
                        timestamp = now,
                        documentNumber = reception.documentNumber
                    )
                )
                reception.lines.forEach { line ->
                    productDao.getById(line.productId) ?: throw ReceptionAbort(ReceptionError.PRODUCT_NOT_FOUND)

                    val existing = lotDao.findByProductAndNumber(line.productId, line.lotNumber)
                    val lotId = when {
                        existing == null -> lotDao.insert(
                            LotEntity(
                                productId = line.productId,
                                lotNumber = line.lotNumber,
                                expiryDate = line.expiryDate,
                                unitPrice = line.unitPrice,
                                stock = 0
                            )
                        )
                        existing.expiryDate != line.expiryDate ->
                            throw ReceptionAbort(ReceptionError.LOT_EXPIRY_MISMATCH, line.lotNumber)
                        else -> existing.id
                    }

                    stockDao.applyMovement(
                        MovementEntity(
                            clientUuid = UUID.randomUUID().toString(),
                            lotId = lotId,
                            type = MovementType.ENTRADA,
                            reason = MovementReason.RECEPCION_PROVEEDOR,
                            quantity = line.quantity,
                            timestamp = now,
                            registeredById = userId,
                            receptionId = id
                        )
                    )
                }
                id
            }
            RegisterReceptionResult.Success(receptionId, reception.lines.size)
        } catch (e: ReceptionAbort) {
            RegisterReceptionResult.Failure(e.error, e.detail)
        } catch (e: SQLiteConstraintException) {
            RegisterReceptionResult.Failure(ReceptionError.STORAGE_ERROR)
        }

    private companion object {
        val DEFAULT_PROVIDERS = listOf("MEDIVEN", "PROVEFARMA", "ÑUÑOA", "CENABAST")
    }
}
