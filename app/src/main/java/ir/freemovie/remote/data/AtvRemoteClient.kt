package ir.freemovie.remote.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPublicKey
import javax.net.ssl.SSLSocket

enum class AtvRemoteStatus {
    DISCONNECTED,
    CONNECTING,
    WAITING_PIN,
    CONNECTED,
    ERROR,
}

data class AtvRemoteState(
    val status: AtvRemoteStatus = AtvRemoteStatus.DISCONNECTED,
    val host: String = "",
    val controlPort: Int = 6466,
    val isPaired: Boolean = false,
    val error: String = "",
)

/**
 * Direct LAN client for the official Android TV Remote v2 protocol.
 * Controls ANY app on the Android TV box (Aparat, Filimo, Namava, Filmnet, YouTube, VLC, etc.)
 * using real system D-Pad, media keys, volume, IME text input, and deep-link launching.
 */
class AtvRemoteClient(context: Context) {
    private val prefs = context.getSharedPreferences("atv_remote_v2", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(
        AtvRemoteState(
            host = prefs.getString("host", "").orEmpty(),
            controlPort = prefs.getInt("port", 6466),
            isPaired = prefs.getBoolean("paired", false),
        ),
    )
    val state: StateFlow<AtvRemoteState> = _state.asStateFlow()

    @Volatile private var pairingSocket: SSLSocket? = null
    @Volatile private var pairingOut: OutputStream? = null
    @Volatile private var pairingIn: InputStream? = null
    @Volatile private var pairingServerKey: RSAPublicKey? = null
    @Volatile private var pairingHost: String = ""

    @Volatile private var controlSocket: SSLSocket? = null
    @Volatile private var controlOut: OutputStream? = null
    private var readerJob: Job? = null
    private val writeLock = Any()

    fun connectIfPaired(fallbackHost: String? = null) {
        val st = _state.value
        if (st.status == AtvRemoteStatus.CONNECTED || st.status == AtvRemoteStatus.CONNECTING || st.status == AtvRemoteStatus.WAITING_PIN) {
            return
        }
        val targetHost = st.host.ifBlank { fallbackHost.orEmpty() }
        if (st.isPaired && targetHost.isNotBlank()) {
            connectControl(targetHost, st.controlPort)
        }
    }

    fun startPairing(host: String, clientName: String = "FreeMovie Remote", pairingPort: Int = 6467) {
        val cleanHost = host.trim()
        if (cleanHost.isEmpty()) {
            _state.value = _state.value.copy(status = AtvRemoteStatus.ERROR, error = "آدرس IP تلویزیون وارد نشده است")
            return
        }
        closePairing()
        closeControl()
        pairingHost = cleanHost
        _state.value = _state.value.copy(status = AtvRemoteStatus.CONNECTING, host = cleanHost, error = "")

        scope.launch {
            runCatching {
                var capturedServerKey: RSAPublicKey? = null
                val sslContext = AtvCertStore.buildSslContext { cert: X509Certificate ->
                    capturedServerKey = cert.publicKey as? RSAPublicKey
                }
                val socket = sslContext.socketFactory.createSocket() as SSLSocket
                socket.soTimeout = 15_000
                socket.connect(InetSocketAddress(cleanHost, pairingPort), 5_000)
                socket.startHandshake()

                val key = capturedServerKey
                    ?: (socket.session.peerCertificates.firstOrNull()?.publicKey as? RSAPublicKey)
                    ?: error("کلید عمومی تلویزیون دریافت نشد")

                val out = socket.outputStream
                val input = socket.inputStream
                pairingSocket = socket
                pairingOut = out
                pairingIn = input
                pairingServerKey = key

                AtvProto.writeDelimited(out, AtvProto.buildPairingRequest(clientName))
                val reqAck = AtvProto.parseFields(AtvProto.readDelimited(input))
                checkStatusOk(reqAck, "درخواست جفت‌سازی رد شد")

                AtvProto.writeDelimited(out, AtvProto.buildPairingOptions())
                val optAck = AtvProto.parseFields(AtvProto.readDelimited(input))
                checkStatusOk(optAck, "تنظیمات جفت‌سازی رد شد")

                AtvProto.writeDelimited(out, AtvProto.buildPairingConfiguration())
                val cfgAck = AtvProto.parseFields(AtvProto.readDelimited(input))
                checkStatusOk(cfgAck, "پیکربندی جفت‌سازی رد شد")

                _state.value = _state.value.copy(status = AtvRemoteStatus.WAITING_PIN, host = cleanHost, error = "")
            }.onFailure { err ->
                closePairing()
                _state.value = _state.value.copy(
                    status = AtvRemoteStatus.ERROR,
                    error = err.message ?: "خطا در اتصال جفت‌سازی (پورت 6467)",
                )
            }
        }
    }

    fun submitPairingPin(pinHex: String) {
        val out = pairingOut
        val input = pairingIn
        val serverKey = pairingServerKey
        val host = pairingHost
        if (out == null || input == null || serverKey == null || host.isBlank()) {
            _state.value = _state.value.copy(status = AtvRemoteStatus.ERROR, error = "ابتدا جفت‌سازی را دوباره شروع کنید")
            return
        }

        scope.launch {
            runCatching {
                val clientKey = AtvCertStore.ensureClientIdentity()
                val (secret, firstByteOk) = AtvProto.computePairingSecret(
                    clientModulus = clientKey.modulus,
                    clientExponent = clientKey.publicExponent,
                    serverModulus = serverKey.modulus,
                    serverExponent = serverKey.publicExponent,
                    pinHex = pinHex,
                )
                if (!firstByteOk) {
                    error("کد ۶ کاراکتری نادرست است")
                }

                AtvProto.writeDelimited(out, AtvProto.buildPairingSecret(secret))
                val secretAck = AtvProto.parseFields(AtvProto.readDelimited(input))
                checkStatusOk(secretAck, "کد تأیید نشد")

                prefs.edit()
                    .putString("host", host)
                    .putInt("port", 6466)
                    .putBoolean("paired", true)
                    .apply()

                closePairing()
                _state.value = AtvRemoteState(
                    status = AtvRemoteStatus.CONNECTING,
                    host = host,
                    controlPort = 6466,
                    isPaired = true,
                )
                connectControl(host, 6466)
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    status = AtvRemoteStatus.WAITING_PIN,
                    error = err.message ?: "کد جفت‌سازی نامعتبر است",
                )
            }
        }
    }

    fun connectControl(host: String, port: Int = 6466) {
        val cleanHost = host.trim()
        if (cleanHost.isEmpty()) return
        closeControl()
        _state.value = _state.value.copy(status = AtvRemoteStatus.CONNECTING, host = cleanHost, controlPort = port, error = "")

        readerJob = scope.launch {
            runCatching {
                val sslContext = AtvCertStore.buildSslContext()
                val socket = sslContext.socketFactory.createSocket() as SSLSocket
                socket.soTimeout = 0
                socket.connect(InetSocketAddress(cleanHost, port), 5_000)
                socket.startHandshake()

                val out = socket.outputStream
                val input = socket.inputStream
                controlSocket = socket
                controlOut = out

                // Complete initial Android TV Remote v2 handshake
                var sentActive = false
                while (isActive && !socket.isClosed) {
                    val frame = AtvProto.readDelimited(input)
                    val fields = AtvProto.parseFields(frame)
                    for (field in fields) {
                        when (field.number) {
                            1 -> { // remote_configure
                                sendRaw(AtvProto.buildRemoteConfigure())
                                if (!sentActive) {
                                    sendRaw(AtvProto.buildRemoteSetActive())
                                    sentActive = true
                                }
                                _state.value = _state.value.copy(
                                    status = AtvRemoteStatus.CONNECTED,
                                    host = cleanHost,
                                    controlPort = port,
                                    isPaired = true,
                                    error = "",
                                )
                            }
                            2 -> { // remote_set_active
                                _state.value = _state.value.copy(
                                    status = AtvRemoteStatus.CONNECTED,
                                    host = cleanHost,
                                    controlPort = port,
                                    isPaired = true,
                                    error = "",
                                )
                            }
                            8 -> { // remote_ping_request
                                val pingVal = AtvProto.parseFields(field.bytes).firstOrNull { it.number == 1 }?.varint ?: 0L
                                sendRaw(AtvProto.buildPingResponse(pingVal))
                            }
                        }
                    }
                }
            }.onFailure { err ->
                if (_state.value.status != AtvRemoteStatus.WAITING_PIN) {
                    _state.value = _state.value.copy(
                        status = AtvRemoteStatus.DISCONNECTED,
                        error = err.message.orEmpty(),
                    )
                }
            }
        }
    }

    suspend fun sendKey(keyCode: Int): Boolean = withContext(Dispatchers.IO) {
        sendRaw(AtvProto.buildKeyInject(keyCode))
    }

    suspend fun launchAppLink(appLink: String): Boolean = withContext(Dispatchers.IO) {
        sendRaw(AtvProto.buildAppLinkLaunch(appLink))
    }

    suspend fun sendText(text: String): Boolean = withContext(Dispatchers.IO) {
        if (text.isEmpty()) return@withContext false
        sendRaw(AtvProto.buildImeBatchEdit(text))
    }

    fun cancelPairing() {
        closePairing()
        _state.value = _state.value.copy(status = AtvRemoteStatus.DISCONNECTED, error = "")
    }

    fun forgetPairing() {
        closePairing()
        closeControl()
        prefs.edit().clear().apply()
        _state.value = AtvRemoteState()
    }

    private fun sendRaw(bytes: ByteArray): Boolean {
        val out = controlOut ?: return false
        return synchronized(writeLock) {
            runCatching {
                AtvProto.writeDelimited(out, bytes)
                true
            }.getOrElse {
                _state.value = _state.value.copy(status = AtvRemoteStatus.DISCONNECTED)
                false
            }
        }
    }

    private fun checkStatusOk(fields: List<AtvProto.Field>, fallbackMsg: String) {
        val status = fields.firstOrNull { it.number == 2 }?.varint?.toInt() ?: 0
        if (status != AtvProto.STATUS_OK) {
            error("$fallbackMsg (status=$status)")
        }
    }

    private fun closePairing() {
        runCatching { pairingSocket?.close() }
        pairingSocket = null
        pairingOut = null
        pairingIn = null
        pairingServerKey = null
    }

    private fun closeControl() {
        readerJob?.cancel()
        readerJob = null
        runCatching { controlSocket?.close() }
        controlSocket = null
        controlOut = null
    }
}
