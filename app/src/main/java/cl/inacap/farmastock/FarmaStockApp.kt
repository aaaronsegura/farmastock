package cl.inacap.farmastock

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import cl.inacap.farmastock.data.work.AlertWatcher
import cl.inacap.farmastock.data.work.WorkScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class FarmaStockApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var alertWatcher: AlertWatcher

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Alertas diarias y sincronización periódica (WorkManager las conserva entre reinicios).
        WorkScheduler.scheduleRecurring(this)
        // Avisos en vivo mientras la app esté abierta.
        alertWatcher.start()
    }
}
