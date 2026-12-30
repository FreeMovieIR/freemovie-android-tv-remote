package ir.freemovie.remote

import ir.freemovie.remote.data.RemoteFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteFormattersTest {
    @Test
    fun `formatDuration handles minutes and hours`() {
        assertEquals("00:00", RemoteFormatters.formatDuration(0L))
        assertEquals("01:25", RemoteFormatters.formatDuration(85_000L))
        assertEquals("1:05:10", RemoteFormatters.formatDuration(3_910_000L))
    }

    @Test
    fun `pin validator requires exactly 6 digits`() {
        assertTrue(RemoteFormatters.isValidPin("482910"))
        assertTrue(RemoteFormatters.isValidPin(" 001234 "))
        assertFalse(RemoteFormatters.isValidPin("12345"))
        assertFalse(RemoteFormatters.isValidPin("12ab56"))
    }

    @Test
    fun `host normalization and port parsing`() {
        assertEquals("192.168.1.42", RemoteFormatters.normalizeHost("http://192.168.1.42:8765/"))
        assertEquals("10.0.0.5", RemoteFormatters.normalizeHost("10.0.0.5"))
        assertEquals(8765, RemoteFormatters.parsePort("invalid"))
        assertEquals(9000, RemoteFormatters.parsePort("9000"))
    }

    @Test
    fun `detectSwipeDirection resolves cardinal gestures`() {
        assertNull(RemoteFormatters.detectSwipeDirection(20f, 30f))
        assertEquals("up", RemoteFormatters.detectSwipeDirection(10f, -120f))
        assertEquals("down", RemoteFormatters.detectSwipeDirection(15f, 140f))
        assertEquals("right", RemoteFormatters.detectSwipeDirection(130f, 20f))
        assertEquals("left", RemoteFormatters.detectSwipeDirection(-130f, -10f))
    }

    @Test
    fun `parsePairUri parses valid qr code payload`() {
        val parsed = RemoteFormatters.parsePairUri(
            "freemovie://pair?host=10.191.14.198&port=8765&pin=482910&name=FreeMovie+TV",
        )
        assertEquals("10.191.14.198", parsed?.host)
        assertEquals(8765, parsed?.port)
        assertEquals("482910", parsed?.pin)
        assertEquals("FreeMovie TV", parsed?.name)
        assertNull(RemoteFormatters.parsePairUri("https://example.com"))
        assertNull(RemoteFormatters.parsePairUri("freemovie://pair?host=10.0.0.1&pin=12"))
    }

    @Test
    fun `update checker compares semantic versions`() {
        assertTrue(ir.freemovie.remote.data.UpdateChecker.isNewerVersion("0.1.0", "v0.2.0"))
        assertTrue(ir.freemovie.remote.data.UpdateChecker.isNewerVersion("0.1.9", "0.2.0"))
        assertFalse(ir.freemovie.remote.data.UpdateChecker.isNewerVersion("0.2.0", "v0.2.0"))
        assertFalse(ir.freemovie.remote.data.UpdateChecker.isNewerVersion("1.0.0", "v0.9.9"))
    }

    @Test
    fun `update checker enforces weekly cadence and snooze`() {
        val now = 1_700_000_000_000L
        val week = ir.freemovie.remote.data.UpdateChecker.WEEK_MS
        assertTrue(ir.freemovie.remote.data.UpdateChecker.shouldCheckNow(0L, now))
        assertFalse(ir.freemovie.remote.data.UpdateChecker.shouldCheckNow(now - (week - 1L), now))
        assertTrue(ir.freemovie.remote.data.UpdateChecker.shouldCheckNow(now - week, now))
        assertTrue(ir.freemovie.remote.data.UpdateChecker.shouldCheckNow(now - 1_000L, now, force = true))

        assertFalse(ir.freemovie.remote.data.UpdateChecker.shouldShowPrompt("0.2.0", "v0.3.0", now - 10_000L, now))
        assertTrue(ir.freemovie.remote.data.UpdateChecker.shouldShowPrompt("0.2.0", "v0.3.0", now - week, now))
        assertEquals("FreeMovieIR/freemovie-tv", ir.freemovie.remote.data.UpdateChecker.TV_REPO)
    }

    @Test
    fun `update checker parses release json and prefers apk asset`() {
        val raw = """
            {
              "tag_name": "v0.3.0",
              "html_url": "https://github.com/FreeMovieIR/freemovie-android-tv-remote/releases/tag/v0.3.0",
              "prerelease": false,
              "draft": false,
              "assets": [
                {"name": "app-release.apk", "browser_download_url": "https://example.com/remote.apk"}
              ]
            }
        """.trimIndent()
        val info = ir.freemovie.remote.data.UpdateChecker.parseReleaseJson(
            raw,
            ir.freemovie.remote.data.UpdateChecker.REMOTE_REPO,
            "0.2.0",
        )
        assertEquals("v0.3.0", info?.tagName)
        assertEquals("https://example.com/remote.apk", info?.downloadUrl)
        assertNull(
            ir.freemovie.remote.data.UpdateChecker.parseReleaseJson(
                raw.replace("\"prerelease\": false", "\"prerelease\": true"),
                ir.freemovie.remote.data.UpdateChecker.REMOTE_REPO,
                "0.2.0",
            ),
        )
    }

    @Test
    fun `remote mode parses persisted key with simple fallback`() {
        assertEquals(RemoteMode.SIMPLE, RemoteMode.fromKey(null))
        assertEquals(RemoteMode.SIMPLE, RemoteMode.fromKey("unknown"))
        assertEquals(RemoteMode.SIMPLE, RemoteMode.fromKey("simple"))
        assertEquals(RemoteMode.ADVANCED, RemoteMode.fromKey("advanced"))
    }

    @Test
    fun `playback speed cycles cleanly through presets`() {
        assertEquals(1.0f, RemoteFormatters.nextPlaybackSpeed(0.75f))
        assertEquals(1.25f, RemoteFormatters.nextPlaybackSpeed(1.0f))
        assertEquals(1.5f, RemoteFormatters.nextPlaybackSpeed(1.25f))
        assertEquals(2.0f, RemoteFormatters.nextPlaybackSpeed(1.5f))
        assertEquals(0.75f, RemoteFormatters.nextPlaybackSpeed(2.0f))
        assertEquals(1.0f, RemoteFormatters.nextPlaybackSpeed(3.0f))
        assertEquals("1x", RemoteFormatters.formatSpeedLabel(1.0f))
        assertEquals("1.25x", RemoteFormatters.formatSpeedLabel(1.25f))
        assertEquals("2x", RemoteFormatters.formatSpeedLabel(2.0f))
    }

    @Test
    fun `routeLabel returns Persian labels for TV routes`() {
        assertEquals("جستجو", RemoteFormatters.routeLabel("search"))
        assertEquals("لیست من", RemoteFormatters.routeLabel("library"))
        assertEquals("دانلودها", RemoteFormatters.routeLabel("downloads"))
        assertEquals("چی ببینم؟", RemoteFormatters.routeLabel("roulette"))
        assertEquals("صفحه اصلی", RemoteFormatters.routeLabel("home"))
        assertEquals("صفحه اصلی", RemoteFormatters.routeLabel("something_else"))
    }
}
