package ir.freemovie.remote.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

/**
 * Widget 3 (3x3): Tactile D-Pad navigation controller with Back, Home, Mute, and Volume.
 */
class FreeMovieDpadWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.updateOfflineNow(context)
        WidgetEngine.refreshAllAsync(context)
    }
}
