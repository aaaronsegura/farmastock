package cl.inacap.farmastock.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cl.inacap.farmastock.domain.model.SyncOutcome
import cl.inacap.farmastock.domain.repository.AlertRepository
import cl.inacap.farmastock.domain.usecase.SyncMovementsUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Envía la cola de movimientos al servidor. Reintenta con espera creciente si no hay red o el servidor falla. */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncMovements: SyncMovementsUseCase
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result =
        when (syncMovements()) {
            is SyncOutcome.Retry -> Result.retry()
            // Sin sesión o sesión vencida: no tiene sentido reintentar solo; se sincroniza al volver a ingresar.
            is SyncOutcome.Done, SyncOutcome.NoSession, SyncOutcome.AuthError -> Result.success()
        }
}

/** Aviso diario (8:00) con el resumen de alertas vigentes, aunque la app esté cerrada. */
@HiltWorker
class DailyAlertsWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val alerts: AlertRepository,
    private val notifier: AlertNotifier
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        alerts.pruneHandled()
        notifier.show(alerts.snapshotActive())
        return Result.success()
    }
}
