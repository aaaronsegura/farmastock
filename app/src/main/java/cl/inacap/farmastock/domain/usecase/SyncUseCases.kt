package cl.inacap.farmastock.domain.usecase

import cl.inacap.farmastock.domain.model.CorrectionResult
import cl.inacap.farmastock.domain.model.SyncOutcome
import cl.inacap.farmastock.domain.model.SyncOverview
import cl.inacap.farmastock.domain.model.SyncRemoteException
import cl.inacap.farmastock.domain.model.SyncVerdictStatus
import cl.inacap.farmastock.domain.repository.MovementSyncRemote
import cl.inacap.farmastock.domain.repository.PendingMovementsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * RNF-08: envía la cola de movimientos al servidor de forma idempotente. Reenviar un uuid ya aplicado no duplica
 * stock: el servidor responde DUPLICATE y el movimiento se da por sincronizado.
 */
class SyncMovementsUseCase @Inject constructor(
    private val store: PendingMovementsStore,
    private val remote: MovementSyncRemote,
    private val observeSession: ObserveSessionUseCase
) {
    suspend operator fun invoke(batchSize: Int = 50): SyncOutcome {
        if (observeSession().value == null) return SyncOutcome.NoSession

        var synced = 0
        var rejected = 0
        while (true) {
            val batch = store.pending(batchSize)
            if (batch.isEmpty()) break

            val verdicts = try {
                remote.send(batch)
            } catch (e: SyncRemoteException) {
                return when (e.kind) {
                    SyncRemoteException.Kind.AUTH -> SyncOutcome.AuthError
                    SyncRemoteException.Kind.NETWORK, SyncRemoteException.Kind.SERVER -> SyncOutcome.Retry
                }
            }

            val byUuid = verdicts.associateBy { it.uuid }
            val accepted = batch.map { it.uuid }.filter {
                val status = byUuid[it]?.status
                status == SyncVerdictStatus.OK || status == SyncVerdictStatus.DUPLICATE
            }
            if (accepted.isNotEmpty()) store.markSynced(accepted)

            var rejectedNow = 0
            batch.forEach { movement ->
                val verdict = byUuid[movement.uuid]
                if (verdict?.status == SyncVerdictStatus.REJECTED) {
                    store.markRejected(movement.uuid, verdict.error ?: "Rechazado por el servidor")
                    rejectedNow++
                }
            }
            synced += accepted.size
            rejected += rejectedNow

            // Si el servidor no respondió por ninguno, se corta para no quedar en un ciclo infinito.
            if (accepted.isEmpty() && rejectedNow == 0) break
        }
        return SyncOutcome.Done(synced, rejected)
    }
}

class ObserveSyncOverviewUseCase @Inject constructor(private val store: PendingMovementsStore) {
    operator fun invoke(): Flow<SyncOverview> =
        combine(store.observePendingCount(), store.observeFailed()) { pending, failed -> SyncOverview(pending, failed) }
}

class CorrectFailedMovementUseCase @Inject constructor(
    private val store: PendingMovementsStore,
    private val observeSession: ObserveSessionUseCase
) {
    suspend operator fun invoke(uuid: String): CorrectionResult {
        val user = observeSession().value?.user ?: return CorrectionResult.NOT_AUTHENTICATED
        return store.correct(uuid, user.id)
    }
}
