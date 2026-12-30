package ir.freemovie.remote.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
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

/**
 * Shared command dispatcher and renderer for all three FreeMovie Remote home-screen widgets:
 * 1. Now Playing Panel (4x2) — [FreeMovieRemoteWidget]
 * 2. Compact Media Bar (4x1) — [FreeMovieMiniPlayerWidget]
 * 3. D-Pad Controller  (3x3) — [FreeMovieDpadWidget]
 */
object WidgetEngine {
    const val ACTION_PREFIX = "ir.freemovie.remote.WIDGET_CMD."

    private val COLOR_PRIMARY = Color.parseColor("#F8FAFC")
    private val COLOR_SECONDARY = Color.parseColor("#CBD5E1")
    private val COLOR_MUTED = Color.parseColor("#94A3B8")
    private val COLOR_AMBER = Color.parseColor("#FBBF24")
    private val COLOR_DARK = Color.parseColor("#0A0F1A")

    fun handleCommandAsync(context: Context, command: String, onDone: () -> Unit) {
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                executeCommand(appCtx, command)
            } finally {
                onDone()
            }
        }
    }

    suspend fun executeCommand(context: Context, command: String) {
        val conn = RemoteStorage(context).loadConnection() ?: run {
            pushOfflineAll(context, "متصل نیست")
            return
        }
        val client = RemoteClient()
        when (command) {
            "toggle" -> client.sendPlayback(conn, RemotePlaybackRequest(action = "toggle"))
            "rw10" -> client.sendPlayback(conn, RemotePlaybackRequest(action = "seek_by", valueMs = -10_000L))
            "ff10" -> client.sendPlayback(conn, RemotePlaybackRequest(action = "seek_by", valueMs = 10_000L))
            "vol_up" -> client.sendPlayback(conn, RemotePlaybackRequest(action = "volume_up"))
            "vol_down" -> client.sendPlayback(conn, RemotePlaybackRequest(action = "volume_down"))
            "mute" -> client.sendPlayback(conn, RemotePlaybackRequest(action = "mute_toggle"))
            "dpad_up" -> client.sendDpad(conn, "up")
            "dpad_down" -> client.sendDpad(conn, "down")
            "dpad_left" -> client.sendDpad(conn, "left")
            "dpad_right" -> client.sendDpad(conn, "right")
            "dpad_ok" -> client.sendDpad(conn, "ok")
            "dpad_back" -> client.sendDpad(conn, "back")
            "dpad_home" -> client.sendDpad(conn, "home")
            else -> return
        }
        val st = client.fetchState(conn)
        if (st is ApiResult.Success) {
            pushStateAll(context, st.data, online = true)
        } else {
            pushOfflineAll(context, conn.tvName)
        }
    }

    fun refreshAllAsync(context: Context) {
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val conn = RemoteStorage(appCtx).loadConnection()
            if (conn == null) {
                pushOfflineAll(appCtx, "متصل نیست")
                return@launch
            }
            val res = RemoteClient().fetchState(conn)
            if (res is ApiResult.Success) {
                pushStateAll(appCtx, res.data, online = true)
            } else {
                pushOfflineAll(appCtx, conn.tvName)
            }
        }
    }

    fun updateOfflineNow(context: Context) {
        val conn = RemoteStorage(context).loadConnection()
        pushOfflineAll(context, conn?.tvName ?: "متصل نیست")
    }

    fun pushStateAll(context: Context, state: RemoteStateResponse, online: Boolean) {
        val tvLabel = state.tvName.ifBlank { "فیری مووی تی‌وی" }
        val np = state.nowPlaying
        val title = if (np.active && np.title.isNotBlank()) np.title else "آماده کنترل تلویزیون"
        val subtitle = when {
            np.active && np.isPlaying -> "در حال پخش"
            np.active -> "متوقف شده"
            online -> "متصل به تلویزیون"
            else -> "در انتظار اتصال"
        }
        val progressPct = if (np.durationMs > 0L) {
            ((np.positionMs.toFloat() / np.durationMs.toFloat()) * 100f).toInt().coerceIn(0, 100)
        } else {
            0
        }
        val timeText = if (np.durationMs > 0L) {
            "${RemoteFormatters.formatDuration(np.positionMs)} / ${RemoteFormatters.formatDuration(np.durationMs)}"
        } else {
            "00:00"
        }
        updateProWidget(context, tvLabel, title, subtitle, timeText, progressPct, np.isPlaying, state.isMuted, online)
        updateMiniWidget(context, tvLabel, title, timeText, progressPct, np.isPlaying, online)
        updateDpadWidget(context, tvLabel, state.isMuted, online)
    }

    fun pushOfflineAll(context: Context, label: String) {
        updateProWidget(
            context = context,
            tvName = label,
            title = "آماده کنترل تلویزیون",
            subtitle = "برای اتصال ضربه بزنید",
            timeText = "00:00",
            progressPct = 0,
            isPlaying = false,
            isMuted = false,
            online = false,
        )
        updateMiniWidget(
            context = context,
            tvName = label,
            title = "فیری مووی ریموت",
            timeText = "آفلاین",
            progressPct = 0,
            isPlaying = false,
            online = false,
        )
        updateDpadWidget(context, label, isMuted = false, online = false)
    }

    private fun updateProWidget(
        context: Context,
        tvName: String,
        title: String,
        subtitle: String,
        timeText: String,
        progressPct: Int,
        isPlaying: Boolean,
        isMuted: Boolean,
        online: Boolean,
    ) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, FreeMovieRemoteWidget::class.java))
        if (ids.isEmpty()) return

        val tvBmp = WidgetTextRenderer.render(context, tvName, 12f, COLOR_AMBER, WidgetTextRenderer.Weight.SEMIBOLD, 190f)
        val titleBmp = WidgetTextRenderer.render(context, title, 15.5f, COLOR_PRIMARY, WidgetTextRenderer.Weight.BOLD, 280f)
        val subBmp = WidgetTextRenderer.render(context, subtitle, 11.5f, COLOR_MUTED, WidgetTextRenderer.Weight.REGULAR, 170f)
        val timeBmp = WidgetTextRenderer.render(context, timeText, 11f, COLOR_SECONDARY, WidgetTextRenderer.Weight.MEDIUM, 110f)

        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_remote_pro)
            bindOpenApp(context, v, R.id.widget_header, 100)
            bindOpenApp(context, v, R.id.widget_title_block, 100)

            v.setImageViewResource(R.id.widget_status_dot, if (online) R.drawable.widget_dot_online else R.drawable.widget_dot_offline)
            v.setImageViewBitmap(R.id.widget_tv_name_img, tvBmp)
            v.setImageViewBitmap(R.id.widget_title_img, titleBmp)
            v.setImageViewBitmap(R.id.widget_subtitle_img, subBmp)
            v.setImageViewBitmap(R.id.widget_time_img, timeBmp)
            v.setProgressBar(R.id.widget_progress, 100, progressPct, false)

            v.setImageViewResource(R.id.widget_play_icon, if (isPlaying) R.drawable.ic_w_pause else R.drawable.ic_w_play)
            v.setImageViewResource(R.id.widget_mute_icon, if (isMuted) R.drawable.ic_w_muted_red else R.drawable.ic_w_mute)
            v.setInt(
                R.id.widget_btn_mute,
                "setBackgroundResource",
                if (isMuted) R.drawable.widget_key_muted_active else R.drawable.widget_key_surface,
            )

            bindCmd(context, v, R.id.widget_btn_vol_down, "vol_down", 101)
            bindCmd(context, v, R.id.widget_btn_rw, "rw10", 102)
            bindCmd(context, v, R.id.widget_btn_play, "toggle", 103)
            bindCmd(context, v, R.id.widget_btn_ff, "ff10", 104)
            bindCmd(context, v, R.id.widget_btn_vol_up, "vol_up", 105)
            bindCmd(context, v, R.id.widget_btn_mute, "mute", 106)
            mgr.updateAppWidget(id, v)
        }
    }

    private fun updateMiniWidget(
        context: Context,
        tvName: String,
        title: String,
        timeText: String,
        progressPct: Int,
        isPlaying: Boolean,
        online: Boolean,
    ) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, FreeMovieMiniPlayerWidget::class.java))
        if (ids.isEmpty()) return

        val titleBmp = WidgetTextRenderer.render(context, title, 13.5f, COLOR_PRIMARY, WidgetTextRenderer.Weight.BOLD, 165f)
        val metaText = if (online) "$tvName · $timeText" else tvName
        val metaBmp = WidgetTextRenderer.render(context, metaText, 11f, COLOR_MUTED, WidgetTextRenderer.Weight.MEDIUM, 165f)

        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_mini_player)
            bindOpenApp(context, v, R.id.mini_info_block, 200)
            v.setImageViewResource(R.id.mini_status_dot, if (online) R.drawable.widget_dot_online else R.drawable.widget_dot_offline)
            v.setImageViewBitmap(R.id.mini_title_img, titleBmp)
            v.setImageViewBitmap(R.id.mini_meta_img, metaBmp)
            v.setProgressBar(R.id.mini_progress, 100, progressPct, false)
            v.setImageViewResource(R.id.mini_play_icon, if (isPlaying) R.drawable.ic_w_pause else R.drawable.ic_w_play)

            bindCmd(context, v, R.id.mini_btn_rw, "rw10", 201)
            bindCmd(context, v, R.id.mini_btn_play, "toggle", 202)
            bindCmd(context, v, R.id.mini_btn_ff, "ff10", 203)
            mgr.updateAppWidget(id, v)
        }
    }

    private fun updateDpadWidget(
        context: Context,
        tvName: String,
        isMuted: Boolean,
        online: Boolean,
    ) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, FreeMovieDpadWidget::class.java))
        if (ids.isEmpty()) return

        val headerBmp = WidgetTextRenderer.render(context, tvName, 12.5f, COLOR_PRIMARY, WidgetTextRenderer.Weight.SEMIBOLD, 150f)
        val okBmp = WidgetTextRenderer.render(context, "تایید", 12.5f, COLOR_DARK, WidgetTextRenderer.Weight.BOLD, 56f)

        for (id in ids) {
            val v = RemoteViews(context.packageName, R.layout.widget_dpad)
            bindOpenApp(context, v, R.id.dpad_header, 300)
            v.setImageViewResource(R.id.dpad_status_dot, if (online) R.drawable.widget_dot_online else R.drawable.widget_dot_offline)
            v.setImageViewBitmap(R.id.dpad_header_img, headerBmp)
            v.setImageViewBitmap(R.id.dpad_ok_img, okBmp)
            v.setImageViewResource(R.id.dpad_mute_icon, if (isMuted) R.drawable.ic_w_muted_red else R.drawable.ic_w_mute)
            v.setInt(
                R.id.dpad_btn_mute,
                "setBackgroundResource",
                if (isMuted) R.drawable.widget_key_muted_active else R.drawable.widget_key_surface,
            )

            bindCmd(context, v, R.id.dpad_btn_up, "dpad_up", 301)
            bindCmd(context, v, R.id.dpad_btn_down, "dpad_down", 302)
            bindCmd(context, v, R.id.dpad_btn_left, "dpad_left", 303)
            bindCmd(context, v, R.id.dpad_btn_right, "dpad_right", 304)
            bindCmd(context, v, R.id.dpad_btn_ok, "dpad_ok", 305)
            bindCmd(context, v, R.id.dpad_btn_back, "dpad_back", 306)
            bindCmd(context, v, R.id.dpad_btn_home, "dpad_home", 307)
            bindCmd(context, v, R.id.dpad_btn_mute, "mute", 308)
            bindCmd(context, v, R.id.dpad_btn_vol_down, "vol_down", 309)
            bindCmd(context, v, R.id.dpad_btn_vol_up, "vol_up", 310)
            mgr.updateAppWidget(id, v)
        }
    }

    private fun bindOpenApp(context: Context, views: RemoteViews, viewId: Int, reqCode: Int) {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            reqCode,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(viewId, openPending)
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
