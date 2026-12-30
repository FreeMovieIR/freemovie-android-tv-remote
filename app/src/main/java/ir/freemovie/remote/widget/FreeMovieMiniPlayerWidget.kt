package ir.freemovie.remote.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

/**
 * Widget 2 (4x1): Compact cinema media strip for quick playback control.
 */
class FreeMovieMiniPlayerWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.updateOfflineNow(context)
        WidgetEngine.refreshAllAsync(context)
    }
}
