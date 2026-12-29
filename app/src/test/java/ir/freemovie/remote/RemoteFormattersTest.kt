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
}
