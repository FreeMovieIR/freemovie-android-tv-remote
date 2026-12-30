package ir.freemovie.remote.widget

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import ir.freemovie.remote.MainActivity
import ir.freemovie.remote.data.RemoteStateResponse

object RemoteNotificationHelper {
    private const val CHANNEL_ID = "fm_remote_controls"
    private const val ALERT_CHANNEL_ID = "fm_remote_alerts"
    private const val NOTIF_ID = 7701
    private const val DISCONNECT_NOTIF_ID = 7702

    fun update(context: Context, state: RemoteStateResponse) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val np = state.nowPlaying
        if (!np.active) {
            mgr.cancel(NOTIF_ID)
            return
        }
        ensureChannel(mgr)
        val openPending = PendingIntent.getActivity(
            context,
            200,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(np.title.ifBlank { "فیری مووی تی‌وی" })
            .setContentText(if (np.isPlaying) "در حال پخش روی ${state.tvName}" else "متوقف شده روی ${state.tvName}")
            .setContentIntent(openPending)
            .setOngoing(np.isPlaying)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, "−۱۰s", cmdPending(context, "rw10", 201))
            .addAction(0, if (np.isPlaying) "مکث" else "پخش", cmdPending(context, "toggle", 202))
            .addAction(0, "+۱۰s", cmdPending(context, "ff10", 203))
            .addAction(0, if (state.isMuted) "وصل صدا" else "بی‌صدا", cmdPending(context, "mute", 204))
            .build()

        runCatching { mgr.notify(NOTIF_ID, notification) }
    }

    fun showDisconnected(context: Context, tvName: String, authExpired: Boolean = false) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        ensureAlertChannel(mgr)
        val openPending = PendingIntent.getActivity(
            context,
            210,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = if (authExpired) "نیاز به اتصال مجدد" else "اتصال به تلویزیون قطع شد"
        val body = if (authExpired) {
            "نشست اتصال با ${tvName.ifBlank { "فیری مووی تی‌وی" }} منقضی شد. دوباره با کد جدید متصل شوید."
        } else {
            "ارتباط با ${tvName.ifBlank { "فیری مووی تی‌وی" }} قطع شده است. در حال بررسی مجدد…"
        }
        val notification = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        runCatching { mgr.notify(DISCONNECT_NOTIF_ID, notification) }
    }

    fun clearDisconnected(context: Context) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        mgr.cancel(DISCONNECT_NOTIF_ID)
    }

    fun clearPlayback(context: Context) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        mgr.cancel(NOTIF_ID)
    }

    fun clear(context: Context) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        mgr.cancel(NOTIF_ID)
        mgr.cancel(DISCONNECT_NOTIF_ID)
    }

    private fun cmdPending(context: Context, cmd: String, code: Int): PendingIntent {
        val intent = Intent(context, FreeMovieRemoteWidget::class.java).apply {
            action = "ir.freemovie.remote.WIDGET_CMD.$cmd"
        }
        return PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun ensureChannel(mgr: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "کنترل پخش فیری مووی", NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
            }
            mgr.createNotificationChannel(ch)
        }
    }

    private fun ensureAlertChannel(mgr: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(ALERT_CHANNEL_ID, "هشدار قطع اتصال ریموت", NotificationManager.IMPORTANCE_DEFAULT).apply {
                setShowBadge(true)
            }
            mgr.createNotificationChannel(ch)
        }
    }
}
