package cl.inacap.farmastock.domain.repository

import cl.inacap.farmastock.domain.model.CorrectionResult
import cl.inacap.farmastock.domain.model.FailedMovement
import cl.inacap.farmastock.domain.model.PendingMovement
import cl.inacap.farmastock.domain.model.SyncVerdict
import kotlinx.coroutines.flow.Flow

/** Cola local de movimientos (tabla `movimiento`). */
interface PendingMovementsStore {
    suspend fun pending(limit: Int): List<PendingMovement>
    suspend fun markSynced(uuids: List<String>)
    suspend fun markRejected(uuid: String, error: String)
    fun observePendingCount(): Flow<Int>
    fun observeFailed(): Flow<List<FailedMovement>>

    /** Crea el movimiento inverso de uno rechazado (RF-04: los errores se corrigen con un movimiento, no editando). */
    suspend fun correct(uuid: String, userId: Long): CorrectionResult
}

/** Envío a la API. Lanza SyncRemoteException si no se pudo conectar o el servidor falló. */
fun interface MovementSyncRemote {
    suspend fun send(batch: List<PendingMovement>): List<SyncVerdict>
}

/** Pide una sincronización en segundo plano en cuanto haya conexión. */
interface SyncScheduler {
    fun requestSync()
}
