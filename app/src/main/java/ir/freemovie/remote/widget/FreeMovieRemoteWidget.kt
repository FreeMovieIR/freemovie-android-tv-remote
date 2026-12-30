package ir.freemovie.remote.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import ir.freemovie.remote.data.RemoteStateResponse

/**
 * Widget 1 (4x2): Full Now Playing & hardware transport panel.
 * Also acts as the shared broadcast receiver for commands from all three widgets.
 */
class FreeMovieRemoteWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.updateOfflineNow(context)
        WidgetEngine.refreshAllAsync(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action.startsWith(WidgetEngine.ACTION_PREFIX)) {
            val command = action.removePrefix(WidgetEngine.ACTION_PREFIX)
            val pendingResult = goAsync()
            WidgetEngine.handleCommandAsync(context, command) {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun refreshFromTvAsync(context: Context) = WidgetEngine.refreshAllAsync(context)

        fun updateAll(context: Context) = WidgetEngine.updateOfflineNow(context)

        fun pushState(context: Context, state: RemoteStateResponse, online: Boolean) =
            WidgetEngine.pushStateAll(context, state, online)
    }
}
