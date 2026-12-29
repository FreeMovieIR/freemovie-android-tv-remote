package ir.freemovie.remote.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import ir.freemovie.remote.MainActivity
import ir.freemovie.remote.R
import ir.freemovie.remote.data.ApiResult
import ir.freemovie.remote.data.RemoteClient
import ir.freemovie.remote.data.RemoteFormatters
import ir.freemovie.remote.data.RemotePlaybackRequest
import ir.freemovie.remote.data.RemoteStateResponse
import ir.freemovie.remote.data.RemoteStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FreeMovieRemoteWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context)
        refreshFromTvAsync(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action.startsWith(ACTION_PREFIX)) {
            val command = action.removePrefix(ACTION_PREFIX)
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    executeCommand(context, command)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private suspend fun executeCommand(context: Context, command: String) {
        val storage = RemoteStorage(context)
        val conn = storage.loadConnection() ?: return
        val client = RemoteClient()
        val req = when (command) {
            "toggle" -> RemotePlaybackRequest(action = "toggle")
            "rw10" -> RemotePlaybackRequest(action = "seek_by", valueMs = -10_000L)
            "ff10" -> RemotePlaybackRequest(action = "seek_by", valueMs = 10_000L)
            "vol_up" -> RemotePlaybackRequest(action = "volume_up")
            "vol_down" -> RemotePlaybackRequest(action = "volume_down")
            "mute" -> RemotePlaybackRequest(action = "mute_toggle")
            else -> return
        }
        client.sendPlayback(conn, req)
        val st = client.fetchState(conn)
        if (st is ApiResult.Success) {
            pushState(context, st.data, online = true)
        } else {
            pushOffline(context, conn.tvName)
        }
    }

    companion object {
        private const val ACTION_PREFIX = "ir.freemovie.remote.WIDGET_CMD."

        fun refreshFromTvAsync(context: Context) {
            val appCtx = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                val conn = RemoteStorage(appCtx).loadConnection()
                if (conn == null) {
                    pushOffline(appCtx, "متصل نیست")
                    return@launch
                }
                val res = RemoteClient().fetchState(conn)
                if (res is ApiResult.Success) {
                    pushState(appCtx, res.data, online = true)
                } else {
                    pushOffline(appCtx, conn.tvName)
                }
            }
        }

        fun updateAll(context: Context) {
            val conn = RemoteStorage(context).loadConnection()
            pushOffline(context, conn?.tvName ?: "متصل نیست")
        }

        fun pushState(context: Context, state: RemoteStateResponse, online: Boolean) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, FreeMovieRemoteWidget::class.java))
            if (ids.isEmpty()) return
            val np = state.nowPlaying
            val progressPct = if (np.durationMs > 0L) {
                ((np.positionMs.toFloat() / np.durationMs.toFloat()) * 100f).toInt().coerceIn(0, 100)
            } else {
                0
            }
            for (id in ids) {
                val views = buildBaseViews(context)
                views.setImageViewResource(
                    R.id.widget_status_dot,
                    if (online) R.drawable.widget_dot_online else R.drawable.widget_dot_offline,
                )
                views.setTextViewText(R.id.widget_tv_name, state.tvName.ifBlank { "فیری مووی تی‌وی" })
                views.setTextViewText(
                    R.id.widget_title,
                    if (np.active && np.title.isNotBlank()) np.title else "آماده کنترل تلویزیون",
                )
                views.setTextViewText(R.id.widget_pos, RemoteFormatters.formatDuration(np.positionMs))
                views.setTextViewText(R.id.widget_dur, RemoteFormatters.formatDuration(np.durationMs))
                views.setProgressBar(R.id.widget_progress, 100, progressPct, false)
                views.setTextViewText(
                    R.id.widget_btn_play,
                    if (np.active) (if (np.isPlaying) "مکث" else "پخش") else "پخش / مکث",
                )
                views.setTextViewText(
                    R.id.widget_btn_mute,
                    if (state.isMuted) "وصل صدا" else "بی‌صدا",
                )
                mgr.updateAppWidget(id, views)
            }
        }

        private fun pushOffline(context: Context, label: String) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, FreeMovieRemoteWidget::class.java))
            if (ids.isEmpty()) return
            for (id in ids) {
                val views = buildBaseViews(context)
                views.setImageViewResource(R.id.widget_status_dot, R.drawable.widget_dot_offline)
                views.setTextViewText(R.id.widget_tv_name, label)
                mgr.updateAppWidget(id, views)
            }
        }

        private fun buildBaseViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_remote_pro)
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                100,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_header, openPending)
            views.setOnClickPendingIntent(R.id.widget_title, openPending)

            bindCmd(context, views, R.id.widget_btn_vol_down, "vol_down", 101)
            bindCmd(context, views, R.id.widget_btn_rw, "rw10", 102)
            bindCmd(context, views, R.id.widget_btn_play, "toggle", 103)
            bindCmd(context, views, R.id.widget_btn_ff, "ff10", 104)
            bindCmd(context, views, R.id.widget_btn_vol_up, "vol_up", 105)
            bindCmd(context, views, R.id.widget_btn_mute, "mute", 106)
            return views
        }

        private fun bindCmd(context: Context, views: RemoteViews, viewId: Int, cmd: String, reqCode: Int) {
            val intent = Intent(context, FreeMovieRemoteWidget::class.java).apply {
                action = "$ACTION_PREFIX$cmd"
            }
            val pending = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(viewId, pending)
        }
    }
}
