package ir.freemovie.remote

import ir.freemovie.remote.data.RemoteLinkDto
import ir.freemovie.remote.data.RemoteLinksResponse
import ir.freemovie.remote.data.RemotePairResponse
import ir.freemovie.remote.data.RemoteQueueItemDto
import ir.freemovie.remote.data.RemoteStateResponse
import ir.freemovie.remote.data.SavedTvConnection
import ir.freemovie.remote.data.UpdateChecker
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteModelsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `saved connection builds stable key and baseUrl`() {
        val conn = SavedTvConnection(
            host = "192.168.1.50",
            port = 8765,
            token = "tok_abc",
            tvName = "Living Room TV",
        )
        assertEquals("192.168.1.50:8765", conn.key)
        assertEquals("http://192.168.1.50:8765", conn.baseUrl)
    }

    @Test
    fun `state response decodes unknown fields gracefully`() {
        val raw = """
            {
              "ok": true,
              "tvName": "Bedroom Box",
              "route": "player",
              "volume": 9,
              "maxVolume": 15,
              "isMuted": false,
              "futureField": "ignored",
              "nowPlaying": {
                "active": true,
                "title": "Dune",
                "isPlaying": true,
                "positionMs": 120000,
                "durationMs": 9000000,
                "speed": 1.25
              },
              "queue": [
                {"id": "q1", "tmdbId": 438631, "title": "Dune"}
              ]
            }
        """.trimIndent()
        val state = json.decodeFromString<RemoteStateResponse>(raw)
        assertTrue(state.ok)
        assertEquals("Bedroom Box", state.tvName)
        assertEquals("player", state.route)
        assertEquals(9, state.volume)
        assertTrue(state.nowPlaying.active)
        assertEquals(1.25f, state.nowPlaying.speed)
        assertEquals(1, state.queue.size)
    }

    @Test
    fun `pair and links responses round-trip via json`() {
        val pair = RemotePairResponse(ok = true, token = "t1", tvName = "Box")
        assertEquals(pair, json.decodeFromString<RemotePairResponse>(json.encodeToString(pair)))

        val links = RemoteLinksResponse(
            ok = true,
            tmdbId = 100,
            type = "movie",
            title = "Sample",
            links = listOf(RemoteLinkDto(quality = "1080p", url = "https://example.com/a.mp4")),
        )
        val decoded = json.decodeFromString<RemoteLinksResponse>(json.encodeToString(links))
        assertEquals("1080p", decoded.links.single().quality)
    }

    @Test
    fun `queue item defaults to movie type`() {
        val item = RemoteQueueItemDto(id = "1", title = "Test")
        assertEquals("movie", item.type)
        assertNull(item.season)
        assertNull(item.episode)
    }

    @Test
    fun `update checker ignores drafts and falls back to html_url`() {
        val draftJson = """
            {
              "tag_name": "v1.0.0",
              "html_url": "https://github.com/FreeMovieIR/freemovie-android-tv-remote/releases/tag/v1.0.0",
              "draft": true,
              "prerelease": false,
              "assets": []
            }
        """.trimIndent()
        assertNull(UpdateChecker.parseReleaseJson(draftJson, UpdateChecker.REMOTE_REPO, "0.2.0"))

        val noApkJson = draftJson.replace("\"draft\": true", "\"draft\": false")
        val info = UpdateChecker.parseReleaseJson(noApkJson, UpdateChecker.REMOTE_REPO, "0.2.0")
        assertEquals("https://github.com/FreeMovieIR/freemovie-android-tv-remote/releases/tag/v1.0.0", info?.downloadUrl)
        assertFalse(UpdateChecker.isNewerVersion("1.0.0", "v1.0.0"))
    }
}
