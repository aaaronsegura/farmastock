package cl.inacap.farmastock.data.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cl.inacap.farmastock.MainActivity
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.AlertItem
import cl.inacap.farmastock.domain.model.AlertType
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Notificación local (RF-07): un solo aviso resumido, sin datos sensibles. */
@Singleton
class AlertNotifier @Inject constructor(@ApplicationContext private val context: Context) {

    /** Devuelve true si la notificación se publicó (false si falta el permiso o no hay nada que avisar). */
    fun show(items: List<AlertItem>): Boolean {
        if (items.isEmpty() || !canNotify()) return false
        ensureChannel()

        val expired = items.count { it.isExpired }
        val soon = items.count { it.type == AlertType.VENCIMIENTO && !it.isExpired }
        val out = items.count { it.type == AlertType.QUIEBRE }
        val low = items.count { it.type == AlertType.STOCK_MINIMO }
        val parts = buildList {
            if (expired > 0) add(context.getString(R.string.notif_expired, expired))
            if (out > 0) add(context.getString(R.string.notif_out, out))
            if (soon > 0) add(context.getString(R.string.notif_soon, soon))
            if (low > 0) add(context.getString(R.string.notif_low, low))
        }

        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_title, items.size))
            .setContentText(parts.joinToString(" · "))
            .setStyle(NotificationCompat.BigTextStyle().bigText(parts.joinToString("\n")))
            .setColor(0xFF0277BD.toInt())
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (e: SecurityException) {
            false
        }
    }

    private fun canNotify(): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun ensureChannel() {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, context.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
    }

    private companion object {
        const val CHANNEL_ID = "alertas_inventario"
        const val NOTIFICATION_ID = 1001
    }
}
