package ir.freemovie.remote

import ir.freemovie.remote.data.AtvProto
import ir.freemovie.remote.data.RemoteTvAppDto
import ir.freemovie.remote.data.TvAppPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger

class AtvProtoTest {

    @Test
    fun `delimited protobuf roundtrip preserves key inject payload`() {
        val msg = AtvProto.buildKeyInject(AtvProto.KEYCODE_DPAD_CENTER)
        val out = ByteArrayOutputStream()
        AtvProto.writeDelimited(out, msg)

        val read = AtvProto.readDelimited(ByteArrayInputStream(out.toByteArray()))
        val topFields = AtvProto.parseFields(read)
        assertEquals(1, topFields.size)
        assertEquals(10, topFields[0].number)

        val keyFields = AtvProto.parseFields(topFields[0].bytes)
        assertEquals(AtvProto.KEYCODE_DPAD_CENTER.toLong(), keyFields.first { it.number == 1 }.varint)
        assertEquals(AtvProto.KEY_DIRECTION_SHORT.toLong(), keyFields.first { it.number == 2 }.varint)
    }

    @Test
    fun `app link launch message encodes link string`() {
        val link = "aparat://home"
        val fields = AtvProto.parseFields(AtvProto.buildAppLinkLaunch(link))
        assertEquals(90, fields[0].number)
        val inner = AtvProto.parseFields(fields[0].bytes)
        assertEquals(1, inner[0].number)
        assertEquals(link, String(inner[0].bytes, Charsets.UTF_8))
    }

    @Test
    fun `ping response encodes matching value`() {
        val fields = AtvProto.parseFields(AtvProto.buildPingResponse(42L))
        assertEquals(9, fields[0].number)
        val inner = AtvProto.parseFields(fields[0].bytes)
        assertEquals(42L, inner.first { it.number == 1 }.varint)
    }

    @Test
    fun `computePairingSecret returns 32 bytes and validates first byte`() {
        val cMod = BigInteger("1234567890ABCDEF", 16)
        val cExp = BigInteger.valueOf(65537)
        val sMod = BigInteger("FEDCBA0987654321", 16)
        val sExp = BigInteger.valueOf(65537)

        val (secret, _) = AtvProto.computePairingSecret(cMod, cExp, sMod, sExp, "00AABB")
        assertEquals(32, secret.size)

        // Build matching PIN using the computed first byte
        val validPin = "%02XAABB".format(secret[0].toInt() and 0xFF)
        val (secret2, matched) = AtvProto.computePairingSecret(cMod, cExp, sMod, sExp, validPin)
        assertTrue(matched)
        assertTrue(secret.contentEquals(secret2))

        // Wrong first byte should report mismatch
        val wrongFirst = "%02XAABB".format((secret[0].toInt() xor 0xFF) and 0xFF)
        val (_, matchedWrong) = AtvProto.computePairingSecret(cMod, cExp, sMod, sExp, wrongFirst)
        assertFalse(matchedWrong)
    }

    @Test
    fun `normalizeDeepLink accepts valid schemes and bare domains`() {
        assertEquals("aparat://home", TvAppPresets.normalizeDeepLink("aparat://home"))
        assertEquals("https://aparat.com/v/abc123", TvAppPresets.normalizeDeepLink("aparat.com/v/abc123"))
        assertEquals("https://www.youtube.com/watch?v=1", TvAppPresets.normalizeDeepLink("https://www.youtube.com/watch?v=1"))
        assertNull(TvAppPresets.normalizeDeepLink("javascript:alert(1)"))
        assertNull(TvAppPresets.normalizeDeepLink("   "))
    }

    @Test
    fun `mergeWithInstalled prefers Persian curated labels and puts media apps first`() {
        val merged = TvAppPresets.mergeWithInstalled(
            listOf(
                RemoteTvAppDto("com.android.settings", "Settings", "other"),
                RemoteTvAppDto("com.sabaidea.aparat.tv", "Aparat", "media"),
                RemoteTvAppDto("com.sabaidea.filimo.tv", "Filimo", "media"),
            ),
        )
        assertEquals(3, merged.size)
        val aparat = merged.firstOrNull { it.packageName == "com.sabaidea.aparat.tv" }
        assertNotNull(aparat)
        assertEquals("آپارات", aparat?.label)
        assertEquals("aparat://home", aparat?.deepLink)
        assertEquals("other", if (merged.last().isMedia) "media" else "other")
    }

    @Test
    fun `mergeWithInstalled returns empty list when TV reports no apps`() {
        assertTrue(TvAppPresets.mergeWithInstalled(emptyList()).isEmpty())
    }
}
