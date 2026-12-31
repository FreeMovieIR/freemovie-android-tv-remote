package ir.freemovie.remote.data

import kotlinx.serialization.Serializable

@Serializable
data class RemoteTvAppDto(
    val packageName: String,
    val label: String,
    val category: String = "other",
)

@Serializable
data class RemoteAppsResponse(
    val ok: Boolean = true,
    val apps: List<RemoteTvAppDto> = emptyList(),
    val error: String = "",
)

@Serializable
data class RemoteAppLaunchRequest(
    val packageName: String = "",
    val deepLink: String = "",
)

/**
 * Unified model for a controllable TV media app, merging live apps discovered via
 * FreeMovie TV (`/api/v1/apps`) with curated Persian labels & verified deep links.
 */
data class ControllableTvApp(
    val packageName: String,
    val label: String,
    val deepLink: String = "",
    val isMedia: Boolean = true,
)

object TvAppPresets {
    val curated: List<ControllableTvApp> = listOf(
        ControllableTvApp("com.sabaidea.aparat.tv", "آپارات", "aparat://home"),
        ControllableTvApp("com.sabaidea.filimo.tv", "فیلیمو", "filimo://"),
        ControllableTvApp("com.shatelland.namava.tv", "نماوا", "namava://"),
        ControllableTvApp("ir.filmnet.android.tv", "فیلم‌نت", "app://filmnet.ir"),
        ControllableTvApp("com.gapfilm.app.tv", "گپ‌فیلم", ""),
        ControllableTvApp("com.lenz.tv", "لنز", ""),
        ControllableTvApp("com.aslmoviez.tv", "اصل‌موویز", ""),
        ControllableTvApp("tv.telewebion", "تلوبیون", ""),
        ControllableTvApp("com.google.android.youtube.tv", "یوتیوب", "https://www.youtube.com"),
        ControllableTvApp("org.videolan.vlc", "VLC", ""),
        ControllableTvApp("com.mitv.videoplayer", "ویدیوپلیر", ""),
        ControllableTvApp("ir.freemovie.tv", "فیری‌مووی", "freemovie://home"),
    )

    private val byPackage = curated.associateBy { it.packageName }

    fun mergeWithInstalled(installed: List<RemoteTvAppDto>): List<ControllableTvApp> {
        if (installed.isEmpty()) return emptyList()
        return installed
            .distinctBy { it.packageName }
            .map { dto ->
                val preset = byPackage[dto.packageName]
                ControllableTvApp(
                    packageName = dto.packageName,
                    label = preset?.label ?: dto.label,
                    deepLink = preset?.deepLink.orEmpty(),
                    isMedia = preset != null || dto.category == "media",
                )
            }
            .sortedWith(compareByDescending<ControllableTvApp> { it.isMedia }.thenBy { it.label })
    }

    /**
     * Normalizes a pasted video or app URL so it can be launched directly on TV.
     * Supports Aparat video/home links, YouTube links, Filimo/Namava schemes, etc.
     */
    fun normalizeDeepLink(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()
        val allowed = listOf("http://", "https://", "aparat://", "filimo://", "namava://", "app://", "lenz://", "vnd.youtube:")
        if (allowed.any { lower.startsWith(it) }) return trimmed
        // Allow bare domain paste like "aparat.com/v/abc123"
        if (lower.startsWith("aparat.com/") || lower.startsWith("www.aparat.com/") || lower.startsWith("youtu.be/") || lower.startsWith("youtube.com/")) {
            return "https://$trimmed"
        }
        return null
    }
}
