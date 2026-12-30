package ir.freemovie.remote.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import androidx.core.content.res.ResourcesCompat
import ir.freemovie.remote.R

/**
 * Renders Persian/RTL text with the bundled Vazirmatn typeface into density-scaled
 * bitmaps so home-screen widgets always use Vazirmatn even on launchers that ignore
 * custom `android:fontFamily` attributes inside RemoteViews.
 */
object WidgetTextRenderer {
    enum class Weight(val fontRes: Int) {
        REGULAR(R.font.vazirmatn_regular),
        MEDIUM(R.font.vazirmatn_medium),
        SEMIBOLD(R.font.vazirmatn_semibold),
        BOLD(R.font.vazirmatn_bold),
    }

    private val typefaceCache = mutableMapOf<Weight, Typeface>()

    fun render(
        context: Context,
        text: String,
        sizeSp: Float,
        color: Int,
        weight: Weight = Weight.REGULAR,
        maxWidthDp: Float = 240f,
    ): Bitmap {
        val safeText = text.ifBlank { " " }
        val metrics = context.resources.displayMetrics
        val textSizePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sizeSp, metrics)
        val maxWidthPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, maxWidthDp, metrics)
            .coerceAtLeast(32f)

        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.color = color
            this.textSize = textSizePx
            typeface = loadTypeface(context, weight)
        }

        val ellipsized = TextUtils.ellipsize(safeText, paint, maxWidthPx, TextUtils.TruncateAt.END).toString()
        val fm = paint.fontMetrics
        val heightPx = (fm.descent - fm.ascent + fm.leading + 4f).toInt().coerceAtLeast(8)
        val widthPx = (paint.measureText(ellipsized) + 4f).toInt().coerceAtLeast(8).coerceAtMost(maxWidthPx.toInt() + 4)

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawText(ellipsized, 2f, -fm.ascent + 2f, paint)
        return bitmap
    }

    private fun loadTypeface(context: Context, weight: Weight): Typeface {
        typefaceCache[weight]?.let { return it }
        val loaded = runCatching {
            ResourcesCompat.getFont(context, weight.fontRes)
        }.getOrNull() ?: Typeface.DEFAULT
        typefaceCache[weight] = loaded
        return loaded
    }
}
