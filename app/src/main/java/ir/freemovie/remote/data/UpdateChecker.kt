package ir.freemovie.remote.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class GhAsset(
    val name: String = "",
    val browser_download_url: String = "",
)

@Serializable
private data class GhRelease(
    val tag_name: String = "",
    val html_url: String = "",
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val assets: List<GhAsset> = emptyList(),
)

object UpdateChecker {
    const val WEEK_MS: Long = 7L * 24L * 60L * 60L * 1000L
    const val REMOTE_REPO: String = "FreeMovieIR/freemovie-android-tv-remote"
    const val TV_REPO: String = "FreeMovieIR/freemovie-tv"

    private val json = Json { ignoreUnknownKeys = true }

    fun shouldCheckNow(lastCheckMs: Long, nowMs: Long, force: Boolean = false): Boolean =
        force || lastCheckMs <= 0L || (nowMs - lastCheckMs) >= WEEK_MS

    fun shouldShowPrompt(
        currentVersion: String,
        latestTag: String,
        snoozedAtMs: Long,
        nowMs: Long,
    ): Boolean {
        if (!isNewerVersion(currentVersion, latestTag)) return false
        return snoozedAtMs <= 0L || (nowMs - snoozedAtMs) >= WEEK_MS
    }

    fun isNewerVersion(currentVersion: String, latestTag: String): Boolean {
        val cur = parseParts(currentVersion)
        val lat = parseParts(latestTag)
        for (i in 0 until maxOf(cur.size, lat.size)) {
            val c = cur.getOrElse(i) { 0 }
            val l = lat.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    fun parseReleaseJson(
        rawJson: String,
        repo: String,
        currentVersion: String,
    ): AppUpdateInfo? {
        val rel = runCatching { json.decodeFromString<GhRelease>(rawJson) }.getOrNull() ?: return null
        if (rel.draft || rel.prerelease) return null
        if (!isNewerVersion(currentVersion, rel.tag_name)) return null
        val apkUrl = rel.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }?.browser_download_url
            ?.takeIf { it.isNotBlank() }
            ?: rel.html_url
        return AppUpdateInfo(tagName = rel.tag_name, downloadUrl = apkUrl, repoName = repo)
    }

    private fun parseParts(raw: String): List<Int> =
        raw.trim().removePrefix("v").removePrefix("V")
            .split(".")
            .mapNotNull { it.filter(Char::isDigit).toIntOrNull() }

    suspend fun checkLatest(
        client: RemoteClient,
        repo: String,
        currentVersion: String,
    ): AppUpdateInfo? {
        val res = client.fetchRawUrl("https://api.github.com/repos/$repo/releases/latest")
        if (res !is ApiResult.Success) return null
        return parseReleaseJson(res.data, repo, currentVersion)
    }
}
