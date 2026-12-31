package ir.freemovie.remote.data

import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.math.BigInteger
import java.security.MessageDigest

/**
 * Minimal zero-dependency protobuf wire-format codec + framing helpers
 * for the Android TV Remote v2 protocol (pairing port 6467, control port 6466).
 */
object AtvProto {
    private const val WIRE_VARINT = 0
    private const val WIRE_LENGTH_DELIMITED = 2
    private const val WIRE_32BIT = 5
    private const val WIRE_64BIT = 1

    const val PROTOCOL_VERSION = 2
    const val STATUS_OK = 200
    const val STATUS_BAD_SECRET = 402

    const val ENCODING_TYPE_HEXADECIMAL = 3
    const val ROLE_TYPE_INPUT = 1

    const val KEY_DIRECTION_SHORT = 3
    const val REMOTE_FEATURE_SET = 622

    // Standard Android KeyEvent codes used by Android TV Remote v2
    const val KEYCODE_HOME = 3
    const val KEYCODE_BACK = 4
    const val KEYCODE_DPAD_UP = 19
    const val KEYCODE_DPAD_DOWN = 20
    const val KEYCODE_DPAD_LEFT = 21
    const val KEYCODE_DPAD_RIGHT = 22
    const val KEYCODE_DPAD_CENTER = 23
    const val KEYCODE_VOLUME_UP = 24
    const val KEYCODE_VOLUME_DOWN = 25
    const val KEYCODE_POWER = 26
    const val KEYCODE_MENU = 82
    const val KEYCODE_MEDIA_PLAY_PAUSE = 85
    const val KEYCODE_MEDIA_STOP = 86
    const val KEYCODE_MEDIA_NEXT = 87
    const val KEYCODE_MEDIA_PREVIOUS = 88
    const val KEYCODE_MEDIA_REWIND = 89
    const val KEYCODE_MEDIA_FAST_FORWARD = 90
    const val KEYCODE_VOLUME_MUTE = 164
    const val KEYCODE_MEDIA_PLAY = 126
    const val KEYCODE_MEDIA_PAUSE = 127

    class Writer {
        private val out = ByteArrayOutputStream()

        fun writeVarintField(fieldNumber: Int, value: Long): Writer {
            writeVarint(((fieldNumber shl 3) or WIRE_VARINT).toLong())
            writeVarint(value)
            return this
        }

        fun writeIntField(fieldNumber: Int, value: Int): Writer =
            writeVarintField(fieldNumber, value.toLong() and 0xFFFFFFFFL)

        fun writeBytesField(fieldNumber: Int, bytes: ByteArray): Writer {
            writeVarint(((fieldNumber shl 3) or WIRE_LENGTH_DELIMITED).toLong())
            writeVarint(bytes.size.toLong())
            out.write(bytes)
            return this
        }

        fun writeStringField(fieldNumber: Int, value: String): Writer =
            writeBytesField(fieldNumber, value.toByteArray(Charsets.UTF_8))

        fun writeMessageField(fieldNumber: Int, build: Writer.() -> Unit): Writer {
            val nested = Writer()
            nested.build()
            return writeBytesField(fieldNumber, nested.toByteArray())
        }

        private fun writeVarint(raw: Long) {
            var v = raw
            while ((v and 0x7FL.inv()) != 0L) {
                out.write(((v.toInt() and 0x7F) or 0x80))
                v = v ushr 7
            }
            out.write(v.toInt() and 0x7F)
        }

        fun toByteArray(): ByteArray = out.toByteArray()
    }

    data class Field(
        val number: Int,
        val wireType: Int,
        val varint: Long = 0L,
        val bytes: ByteArray = EMPTY,
    )

    private val EMPTY = ByteArray(0)

    fun parseFields(data: ByteArray): List<Field> {
        val fields = mutableListOf<Field>()
        var pos = 0
        while (pos < data.size) {
            val (tag, nextPos1) = readVarint(data, pos)
            pos = nextPos1
            val number = (tag ushr 3).toInt()
            val wireType = (tag and 0x7L).toInt()
            when (wireType) {
                WIRE_VARINT -> {
                    val (value, nextPos2) = readVarint(data, pos)
                    pos = nextPos2
                    fields.add(Field(number, wireType, varint = value))
                }
                WIRE_LENGTH_DELIMITED -> {
                    val (lenLong, nextPos2) = readVarint(data, pos)
                    val len = lenLong.toInt()
                    if (len < 0 || nextPos2 + len > data.size) {
                        throw IllegalArgumentException("Invalid protobuf length: $len")
                    }
                    val slice = data.copyOfRange(nextPos2, nextPos2 + len)
                    pos = nextPos2 + len
                    fields.add(Field(number, wireType, bytes = slice))
                }
                WIRE_32BIT -> {
                    pos += 4
                }
                WIRE_64BIT -> {
                    pos += 8
                }
                else -> throw IllegalArgumentException("Unsupported wire type: $wireType")
            }
        }
        return fields
    }

    private fun readVarint(data: ByteArray, start: Int): Pair<Long, Int> {
        var result = 0L
        var shift = 0
        var pos = start
        while (pos < data.size && shift < 64) {
            val b = data[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if ((b and 0x80) == 0) return result to pos
            shift += 7
        }
        throw IllegalArgumentException("Malformed varint")
    }

    /** Writes a varint-length-prefixed protobuf message to a TLS socket stream. */
    fun writeDelimited(out: OutputStream, message: ByteArray) {
        val lenOut = ByteArrayOutputStream()
        var v = message.size
        while ((v and 0x7F.inv()) != 0) {
            lenOut.write((v and 0x7F) or 0x80)
            v = v ushr 7
        }
        lenOut.write(v and 0x7F)
        out.write(lenOut.toByteArray())
        out.write(message)
        out.flush()
    }

    /** Reads one varint-length-prefixed protobuf message from a TLS socket stream. */
    fun readDelimited(input: InputStream, maxSize: Int = 64 * 1024): ByteArray {
        var length = 0
        var shift = 0
        while (shift < 32) {
            val b = input.read()
            if (b < 0) throw EOFException("Stream closed")
            length = length or ((b and 0x7F) shl shift)
            if ((b and 0x80) == 0) break
            shift += 7
        }
        if (length < 0 || length > maxSize) {
            throw IllegalArgumentException("Invalid frame length: $length")
        }
        val buf = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(buf, offset, length - offset)
            if (read < 0) throw EOFException("Unexpected EOF")
            offset += read
        }
        return buf
    }

    // --- Pairing messages (port 6467) ---

    fun buildPairingRequest(clientName: String, serviceName: String = "freemovie-remote"): ByteArray =
        Writer()
            .writeIntField(1, PROTOCOL_VERSION)
            .writeIntField(2, STATUS_OK)
            .writeMessageField(10) {
                writeStringField(1, serviceName)
                writeStringField(2, clientName)
            }
            .toByteArray()

    fun buildPairingOptions(): ByteArray =
        Writer()
            .writeIntField(1, PROTOCOL_VERSION)
            .writeIntField(2, STATUS_OK)
            .writeMessageField(20) {
                writeMessageField(1) {
                    writeIntField(1, ENCODING_TYPE_HEXADECIMAL)
                    writeIntField(2, 6)
                }
                writeIntField(3, ROLE_TYPE_INPUT)
            }
            .toByteArray()

    fun buildPairingConfiguration(): ByteArray =
        Writer()
            .writeIntField(1, PROTOCOL_VERSION)
            .writeIntField(2, STATUS_OK)
            .writeMessageField(30) {
                writeMessageField(1) {
                    writeIntField(1, ENCODING_TYPE_HEXADECIMAL)
                    writeIntField(2, 6)
                }
                writeIntField(2, ROLE_TYPE_INPUT)
            }
            .toByteArray()

    fun buildPairingSecret(secret: ByteArray): ByteArray =
        Writer()
            .writeIntField(1, PROTOCOL_VERSION)
            .writeIntField(2, STATUS_OK)
            .writeMessageField(40) {
                writeBytesField(1, secret)
            }
            .toByteArray()

    /**
     * Computes the Android TV Remote v2 pairing SHA-256 secret:
     * SHA-256(clientMod + clientExp + serverMod + serverExp + pinBytes[1..2]).
     * Returns Pair(secretHash, pinFirstByteMatches).
     */
    fun computePairingSecret(
        clientModulus: BigInteger,
        clientExponent: BigInteger,
        serverModulus: BigInteger,
        serverExponent: BigInteger,
        pinHex: String,
    ): Pair<ByteArray, Boolean> {
        val clean = pinHex.trim().uppercase()
        require(clean.length == 6 && clean.all { it in '0'..'9' || it in 'A'..'F' }) {
            "PIN must be 6 hexadecimal characters"
        }
        val pinBytes = hexToBytes(clean)
        val md = MessageDigest.getInstance("SHA-256")
        md.update(toUnsignedBytes(clientModulus))
        md.update(toUnsignedBytes(clientExponent))
        md.update(toUnsignedBytes(serverModulus))
        md.update(toUnsignedBytes(serverExponent))
        md.update(pinBytes, 1, 2)
        val digest = md.digest()
        return digest to (digest[0] == pinBytes[0])
    }

    internal fun toUnsignedBytes(value: BigInteger): ByteArray {
        val raw = value.toByteArray()
        return if (raw.size > 1 && raw[0] == 0.toByte()) raw.copyOfRange(1, raw.size) else raw
    }

    internal fun hexToBytes(hex: String): ByteArray {
        val out = ByteArray(hex.length / 2)
        var i = 0
        while (i < hex.length) {
            out[i / 2] = hex.substring(i, i + 2).toInt(16).toByte()
            i += 2
        }
        return out
    }

    // --- Remote control messages (port 6466) ---

    fun buildRemoteConfigure(
        code1: Int = REMOTE_FEATURE_SET,
        model: String = "FreeMovieRemote",
        vendor: String = "FreeMovie",
        packageName: String = "ir.freemovie.remote",
        appVersion: String = "1.0.0",
    ): ByteArray =
        Writer()
            .writeMessageField(1) {
                writeIntField(1, code1)
                writeMessageField(2) {
                    writeStringField(1, model)
                    writeStringField(2, vendor)
                    writeIntField(3, 1)
                    writeStringField(4, "1")
                    writeStringField(5, packageName)
                    writeStringField(6, appVersion)
                }
            }
            .toByteArray()

    fun buildRemoteSetActive(active: Int = REMOTE_FEATURE_SET): ByteArray =
        Writer()
            .writeMessageField(2) {
                writeIntField(1, active)
            }
            .toByteArray()

    fun buildPingResponse(val1: Long): ByteArray =
        Writer()
            .writeMessageField(9) {
                writeVarintField(1, val1)
            }
            .toByteArray()

    fun buildKeyInject(keyCode: Int, direction: Int = KEY_DIRECTION_SHORT): ByteArray =
        Writer()
            .writeMessageField(10) {
                writeIntField(1, keyCode)
                writeIntField(2, direction)
            }
            .toByteArray()

    fun buildAppLinkLaunch(appLink: String): ByteArray =
        Writer()
            .writeMessageField(90) {
                writeStringField(1, appLink)
            }
            .toByteArray()

    fun buildImeBatchEdit(text: String, imeCounter: Int = 1, fieldCounter: Int = 1): ByteArray =
        Writer()
            .writeMessageField(20) {
                writeIntField(1, imeCounter)
                writeIntField(2, fieldCounter)
                writeMessageField(3) {
                    writeIntField(1, 0)
                    writeMessageField(2) {
                        writeIntField(1, text.length)
                        writeIntField(2, text.length)
                        writeStringField(3, text)
                    }
                }
            }
            .toByteArray()
}
