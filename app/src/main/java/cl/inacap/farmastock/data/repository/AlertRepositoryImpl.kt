package cl.inacap.farmastock.data.repository

import android.database.sqlite.SQLiteConstraintException
import cl.inacap.farmastock.data.local.dao.AlertDao
import cl.inacap.farmastock.data.local.dao.LotDao
import cl.inacap.farmastock.data.local.dao.ParameterDao
import cl.inacap.farmastock.data.local.dao.ProductDao
import cl.inacap.farmastock.data.local.entity.AlertEntity
import cl.inacap.farmastock.data.local.entity.ParameterEntity
import cl.inacap.farmastock.data.local.mapper.toDomain
import cl.inacap.farmastock.domain.model.AlertItem
import cl.inacap.farmastock.domain.model.AlertStatus
import cl.inacap.farmastock.domain.model.DEFAULT_EXPIRY_ALERT_DAYS
import cl.inacap.farmastock.domain.model.alertKey
import cl.inacap.farmastock.domain.model.computeAlerts
import cl.inacap.farmastock.domain.repository.AlertRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class AlertRepositoryImpl @Inject constructor(
    private val productDao: ProductDao,
    private val lotDao: LotDao,
    private val alertDao: AlertDao,
    private val parameterDao: ParameterDao,
    private val clock: Clock
) : AlertRepository {

    override fun observeWarnDays(): Flow<Int> =
        parameterDao.observe(KEY_DAYS)
            .map { it?.toIntOrNull()?.coerceIn(15, 365) ?: DEFAULT_EXPIRY_ALERT_DAYS }
            .distinctUntilChanged()

    override suspend fun setWarnDays(days: Int) {
        parameterDao.upsert(ParameterEntity(KEY_DAYS, days.toString()))
    }

    /** Todas las condiciones vigentes, atendidas o no. Reacciona a cambios de stock, lotes y parámetro. */
    private fun conditions(): Flow<List<AlertItem>> =
        observeWarnDays().flatMapLatest { days ->
            val today = LocalDate.now(clock)
            val limit = today.plusDays(days.toLong()).toEpochDay()
            combine(productDao.observeWithStock(""), lotDao.observeExpiring(limit)) { products, lots ->
                computeAlerts(products.map { it.toDomain() }, lots.map { it.toDomain() }, today, days)
            }
        }

    override fun observeActive(): Flow<List<AlertItem>> =
        combine(conditions(), alertDao.observeHandled()) { items, handled ->
            val handledKeys = handled.map { alertKey(it.type, it.productId, it.lotId) }.toSet()
            items.filter { it.key !in handledKeys }
        }

    override suspend fun snapshotActive(): List<AlertItem> = observeActive().first()

    override suspend fun markHandled(item: AlertItem, userId: Long) {
        val alreadyHandled = alertDao.getHandled().any { alertKey(it.type, it.productId, it.lotId) == item.key }
        if (alreadyHandled) return
        fun entity(handledBy: Long?) = AlertEntity(
            productId = item.product.id,
            lotId = item.lot?.id,
            type = item.type,
            status = AlertStatus.ATENDIDA,
            generatedAt = Instant.now(clock),
            handledById = handledBy
        )
        try {
            alertDao.insert(entity(userId))
        } catch (e: SQLiteConstraintException) {
            // El usuario de la sesión no está en la tabla local: se guarda igual, sin responsable.
            alertDao.insert(entity(null))
        }
    }

    override suspend fun pruneHandled() {
        val handled = alertDao.getHandled()
        if (handled.isEmpty()) return
        val current = conditions().first().map { it.key }.toSet()
        val stale = handled.filter { alertKey(it.type, it.productId, it.lotId) !in current }.map { it.id }
        if (stale.isNotEmpty()) alertDao.delete(stale)
    }

    private companion object {
        const val KEY_DAYS = "dias_alerta_vencimiento"
    }
}
