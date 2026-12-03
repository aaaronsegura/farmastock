package cl.inacap.farmastock.data.work

import android.content.Context
import cl.inacap.farmastock.di.ApplicationScope
import cl.inacap.farmastock.domain.repository.AlertRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Vigilancia reactiva: mientras la app esté viva, cada vez que el stock o los lotes cambian y aparece una alerta nueva
 * se notifica. Recuerda qué alertas ya avisó para no repetirse (el aviso diario de [DailyAlertsWorker] cubre el resto).
 */
@Singleton
class AlertWatcher @Inject constructor(
    private val alerts: AlertRepository,
    private val notifier: AlertNotifier,
    @ApplicationContext context: Context,
    @ApplicationScope private val scope: CoroutineScope
) {
    private val prefs = context.getSharedPreferences("alert_watcher", Context.MODE_PRIVATE)
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            alerts.observeActive().collect { items ->
                alerts.pruneHandled()
                val known = prefs.getStringSet(KEY_NOTIFIED, emptySet()).orEmpty()
                val fresh = items.filter { it.key !in known }
                // Si no se pudo avisar (sin permiso), no se marcan como avisadas: se reintenta cuando se conceda.
                val delivered = fresh.isEmpty() || notifier.show(fresh)
                if (delivered) prefs.edit().putStringSet(KEY_NOTIFIED, items.map { it.key }.toSet()).apply()
            }
        }
    }

    private companion object {
        const val KEY_NOTIFIED = "notified_keys"
    }
}
