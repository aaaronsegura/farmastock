package cl.inacap.farmastock.domain.repository

import cl.inacap.farmastock.domain.model.AlertItem
import kotlinx.coroutines.flow.Flow

interface AlertRepository {
    /** Alertas vigentes que nadie ha marcado como atendidas. Se actualiza sola al cambiar el stock. */
    fun observeActive(): Flow<List<AlertItem>>

    suspend fun snapshotActive(): List<AlertItem>

    suspend fun markHandled(item: AlertItem, userId: Long)

    /** Olvida las alertas atendidas cuya condición ya se resolvió: si vuelve a ocurrir, vuelve a avisar. */
    suspend fun pruneHandled()

    fun observeWarnDays(): Flow<Int>
    suspend fun setWarnDays(days: Int)
}
