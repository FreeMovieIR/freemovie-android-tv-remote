package ir.freemovie.remote.data

object RemoteFormatters {
    fun formatDuration(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }

    fun formatDelay(ms: Long): String {
        val seconds = ms / 1000.0
        return when {
            ms == 0L -> "۰ ثانیه"
            ms > 0L -> String.format("+%.2f ثانیه", seconds)
            else -> String.format("%.2f ثانیه", seconds)
        }
    }

    fun isValidPin(pin: String): Boolean {
        val trimmed = pin.trim()
        return trimmed.length == 6 && trimmed.all { it in '0'..'9' }
    }

    fun normalizeHost(raw: String): String =
        raw.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
            .substringBefore(":")
            .trim()

    fun parsePort(raw: String, fallback: Int = 8765): Int {
        val parsed = raw.trim().toIntOrNull() ?: return fallback
        return if (parsed in 1..65535) parsed else fallback
    }

    fun aspectLabel(mode: String): String = when (mode.lowercase()) {
        "zoom" -> "تمام‌صفحه"
        "fill" -> "کشیده"
        else -> "تناسب اصلی"
    }

    fun nextPlaybackSpeed(current: Float): Float {
        val steps = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val idx = steps.indexOfFirst { kotlin.math.abs(it - current) < 0.05f }
        return if (idx < 0) 1.0f else steps[(idx + 1) % steps.size]
    }

    fun routeLabel(route: String): String = when (route.lowercase()) {
        "search" -> "جستجو"
        "library" -> "لیست من"
        "downloads" -> "دانلودها"
        "roulette" -> "چی ببینم؟"
        "passport" -> "سینماپاس"
        "settings" -> "تنظیمات"
        "detail" -> "جزئیات"
        "player" -> "پخش‌کننده"
        else -> "صفحه اصلی"
    }

    fun formatSpeedLabel(speed: Float): String {
        val rounded = (speed * 100f).toInt() / 100f
        return when {
            rounded == rounded.toInt().toFloat() -> "${rounded.toInt()}x"
            else -> "${rounded}x"
        }
    }

    fun detectSwipeDirection(dx: Float, dy: Float, thresholdPx: Float = 90f): String? {
        val absX = kotlin.math.abs(dx)
        val absY = kotlin.math.abs(dy)
        if (maxOf(absX, absY) < thresholdPx) return null
        return if (absX > absY) {
            if (dx > 0f) "right" else "left"
        } else {
            if (dy > 0f) "down" else "up"
        }
    }

    data class PairQrPayload(val host: String, val port: Int, val pin: String, val name: String)

    fun parsePairUri(raw: String): PairQrPayload? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("freemovie://pair", ignoreCase = true)) return null
        val qIdx = trimmed.indexOf('?')
        if (qIdx < 0 || qIdx == trimmed.lastIndex) return null
        val params = trimmed.substring(qIdx + 1)
            .split('&')
            .mapNotNull { pair ->
                val eq = pair.indexOf('=')
                if (eq <= 0) return@mapNotNull null
                val k = java.net.URLDecoder.decode(pair.substring(0, eq), "UTF-8").lowercase()
                val v = java.net.URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
                k to v
            }.toMap()
        val host = normalizeHost(params["host"].orEmpty())
        val port = parsePort(params["port"].orEmpty())
        val pin = params["pin"].orEmpty().trim()
        if (host.isBlank() || !isValidPin(pin)) return null
        return PairQrPayload(
            host = host,
            port = port,
            pin = pin,
            name = params["name"].orEmpty().ifBlank { "FreeMovie TV" },
        )
    }
}
