package ir.freemovie.remote.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import ir.freemovie.remote.R

object FmColors {
    val Background = Color(0xFF020617)
    val OledBlack = Color(0xFF000000)
    val SurfaceDeep = Color(0xFF0F172A)
    val Surface = Color(0xFF1E293B)
    val Border = Color(0xFF334155)
    val Accent = Color(0xFFF59E0B)
    val AccentBright = Color(0xFFFBBF24)
    val AccentSoft = Color(0x33F59E0B)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextMuted = Color(0xFF94A3B8)
    val Success = Color(0xFF22C55E)
    val Danger = Color(0xFFEF4444)
}

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
    labelSmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp),
)

@Composable
fun FreeMovieRemoteTheme(
    oledMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val bg = if (oledMode) FmColors.OledBlack else FmColors.Background
    val surfaceDeep = if (oledMode) Color(0xFF0A0A0A) else FmColors.SurfaceDeep
    val surface = if (oledMode) Color(0xFF141414) else FmColors.Surface
    val scheme = darkColorScheme(
        primary = FmColors.Accent,
        onPrimary = bg,
        secondary = FmColors.AccentBright,
        onSecondary = bg,
        background = bg,
        onBackground = FmColors.TextPrimary,
        surface = surface,
        onSurface = FmColors.TextPrimary,
        surfaceVariant = surfaceDeep,
        onSurfaceVariant = FmColors.TextMuted,
        outline = FmColors.Border,
        error = FmColors.Danger,
    )
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            content = content,
        )
    }
}
