package ir.freemovie.remote

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.freemovie.remote.data.ApiResult
import ir.freemovie.remote.data.AppUpdateInfo
import ir.freemovie.remote.data.AtvProto
import ir.freemovie.remote.data.AtvRemoteClient
import ir.freemovie.remote.data.AtvRemoteState
import ir.freemovie.remote.data.AtvRemoteStatus
import ir.freemovie.remote.data.ConnectionEvent
import ir.freemovie.remote.data.ConnectionMonitor
import ir.freemovie.remote.data.ConnectionStatus
import ir.freemovie.remote.data.ControllableTvApp
import ir.freemovie.remote.data.DiscoveredTv
import ir.freemovie.remote.data.PrivateListeningEngine
import ir.freemovie.remote.data.RemoteCastRequest
import ir.freemovie.remote.data.RemoteClient
import ir.freemovie.remote.data.RemoteFormatters
import ir.freemovie.remote.data.RemoteLinksResponse
import ir.freemovie.remote.data.RemotePlaybackRequest
import ir.freemovie.remote.data.RemoteQueueItemDto
import ir.freemovie.remote.data.RemoteQueueModifyRequest
import ir.freemovie.remote.data.RemoteStateResponse
import ir.freemovie.remote.data.RemoteStorage
import ir.freemovie.remote.data.RemoteTitleDto
import ir.freemovie.remote.data.SavedTvConnection
import ir.freemovie.remote.data.TvAppPresets
import ir.freemovie.remote.data.TvDiscovery
import ir.freemovie.remote.data.UpdateChecker
import ir.freemovie.remote.widget.FreeMovieRemoteWidget
import ir.freemovie.remote.widget.RemoteNotificationHelper
import ir.freemovie.remote.widget.WidgetEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class RemoteMode(val key: String) {
    SIMPLE(RemoteStorage.MODE_SIMPLE),
    ADVANCED(RemoteStorage.MODE_ADVANCED),
    ;

    companion object {
        fun fromKey(raw: String?): RemoteMode =
            if (raw == ADVANCED.key) ADVANCED else SIMPLE
    }
}

data class RemoteUiState(
    val connection: SavedTvConnection? = null,
    val savedConnections: List<SavedTvConnection> = emptyList(),
    val connectionStatus: ConnectionStatus = ConnectionStatus.UNPAIRED,
    val connectedOnline: Boolean = false,
    val lastSeenOnlineAtMs: Long = 0L,
    val tvState: RemoteStateResponse = RemoteStateResponse(),
    val discoveredTvs: List<DiscoveredTv> = emptyList(),
    val scanning: Boolean = false,
    val pairingBusy: Boolean = false,
    val connectError: String? = null,
    val toastMessage: String? = null,
    val trending: List<RemoteTitleDto> = emptyList(),
    val searchResults: List<RemoteTitleDto> = emptyList(),
    val catalogBusy: Boolean = false,
    val selectedTitle: RemoteTitleDto? = null,
    val selectedLinks: RemoteLinksResponse? = null,
    val linksBusy: Boolean = false,
    val sleepRemainingSec: Int = 0,
    val privateListeningActive: Boolean = false,
    val oledMode: Boolean = false,
    val hardwareVolumeEnabled: Boolean = true,
    val remoteMode: RemoteMode = RemoteMode.SIMPLE,
    val touchLocked: Boolean = false,
    val remoteUpdate: AppUpdateInfo? = null,
    val tvUpdate: AppUpdateInfo? = null,
    val checkingUpdates: Boolean = false,
    val tvApps: List<ControllableTvApp> = emptyList(),
    val loadingApps: Boolean = false,
    val atvState: AtvRemoteState = AtvRemoteState(),
)

class RemoteViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = RemoteStorage(application)
    private val client = RemoteClient()
    private val discovery = TvDiscovery(application)
    private val privateAudio = PrivateListeningEngine()
    private val atvClient = AtvRemoteClient(application)

    private val _uiState = MutableStateFlow(
        storage.loadConnection().let { saved ->
            RemoteUiState(
                connection = saved,
                savedConnections = storage.loadSavedConnections(),
                connectionStatus = if (saved != null) ConnectionStatus.CHECKING else ConnectionStatus.UNPAIRED,
                oledMode = storage.oledMode,
                hardwareVolumeEnabled = storage.hardwareVolumeEnabled,
                remoteMode = RemoteMode.fromKey(storage.remoteModeKey),
            )
        },
    )
    val uiState: StateFlow<RemoteUiState> = _uiState.asStateFlow()

    private var pollJob: Job? = null
    private var sleepJob: Job? = null
    private var consecutiveFailures: Int = 0

    init {
        viewModelScope.launch {
            discovery.devices.collect { list ->
                _uiState.value = _uiState.value.copy(discoveredTvs = list)
            }
        }
        viewModelScope.launch {
            discovery.scanning.collect { active ->
                _uiState.value = _uiState.value.copy(scanning = active)
            }
        }
        viewModelScope.launch {
            atvClient.state.collect { st ->
                _uiState.value = _uiState.value.copy(atvState = st)
            }
        }
        checkForUpdates(force = false)
        if (_uiState.value.connection != null) {
            startPolling()
            loadTrending()
            loadTvApps()
            atvClient.connectIfPaired(_uiState.value.connection?.host)
        } else {
            discovery.startScan()
        }
    }

    fun loadTvApps() {
        val conn = _uiState.value.connection ?: run {
            _uiState.value = _uiState.value.copy(tvApps = emptyList(), loadingApps = false)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loadingApps = true)
            when (val res = client.fetchApps(conn)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        tvApps = TvAppPresets.mergeWithInstalled(res.data.apps),
                        loadingApps = false,
                    )
                }
                is ApiResult.Failure -> {
                    _uiState.value = _uiState.value.copy(
                        loadingApps = false,
                    )
                }
            }
        }
    }

    fun launchTvApp(app: ControllableTvApp) {
        viewModelScope.launch {
            val conn = _uiState.value.connection
            if (conn != null) {
                val res = client.launchApp(conn, packageName = app.packageName, deepLink = "")
                if (res is ApiResult.Success) {
                    showToast("${app.label} روی تلویزیون باز شد")
                    return@launch
                }
            }
            if (app.deepLink.isNotBlank() && _uiState.value.atvState.status == AtvRemoteStatus.CONNECTED) {
                val ok = atvClient.launchAppLink(app.deepLink)
                showToast(if (ok) "${app.label} روی تلویزیون باز شد" else "خطا در باز کردن ${app.label}")
            } else {
                showToast("برای باز کردن ${app.label}، به تلویزیون متصل شوید")
            }
        }
    }

    fun launchDeepLink(rawUrl: String) {
        val normalized = TvAppPresets.normalizeDeepLink(rawUrl)
        if (normalized == null) {
            showToast("لینک معتبر نیست (مثلاً لینک آپارات یا یوتیوب)")
            return
        }
        viewModelScope.launch {
            val conn = _uiState.value.connection
            if (conn != null) {
                val res = client.launchApp(conn, deepLink = normalized)
                if (res is ApiResult.Success) {
                    showToast("لینک روی تلویزیون باز شد")
                    return@launch
                }
            }
            if (_uiState.value.atvState.status == AtvRemoteStatus.CONNECTED) {
                val ok = atvClient.launchAppLink(normalized)
                showToast(if (ok) "لینک روی تلویزیون باز شد" else "ارسال لینک ناموفق بود")
            } else {
                showToast("ابتدا کنترل سیستم یا فیری‌مووی تی‌وی را وصل کنید")
            }
        }
    }

    fun startSystemPairing(customHost: String = "") {
        val host = customHost.ifBlank { _uiState.value.connection?.host.orEmpty() }
            .ifBlank { _uiState.value.atvState.host }
            .ifBlank { _uiState.value.discoveredTvs.firstOrNull()?.host.orEmpty() }
        val deviceName = Build.MODEL?.takeIf { it.isNotBlank() } ?: "FreeMovie Remote"
        atvClient.startPairing(host, deviceName)
    }

    fun submitSystemPairingPin(pin: String) {
        atvClient.submitPairingPin(pin)
    }

    fun cancelSystemPairing() {
        atvClient.cancelPairing()
    }

    fun connectSystemRemote() {
        val host = _uiState.value.atvState.host.ifBlank { _uiState.value.connection?.host.orEmpty() }
        if (host.isNotBlank()) {
            atvClient.connectControl(host, _uiState.value.atvState.controlPort)
        }
    }

    fun sendSystemKey(keyCode: Int) {
        if (_uiState.value.touchLocked) return
        viewModelScope.launch {
            val ok = atvClient.sendKey(keyCode)
            if (!ok) {
                showToast("ابتدا کنترل سیستم را به تلویزیون متصل کنید")
            }
        }
    }

    fun sendSystemText(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val ok = atvClient.sendText(text)
            showToast(if (ok) "متن به تلویزیون ارسال شد" else "ابتدا کنترل سیستم را متصل کنید")
        }
    }

    fun forgetSystemPairing() {
        atvClient.forgetPairing()
    }

    fun checkForUpdates(force: Boolean = true) {
        viewModelScope.launch {
            val nowMs = System.currentTimeMillis()
            val tvVersion = _uiState.value.tvState.appVersion.ifBlank { "0.1.0" }
            val cachedRemote = storage.loadCachedUpdate(isRemote = true)
                ?.takeIf { UpdateChecker.isNewerVersion(BuildConfig.VERSION_NAME, it.tagName) }
            val cachedTv = storage.loadCachedUpdate(isRemote = false)
                ?.takeIf { UpdateChecker.isNewerVersion(tvVersion, it.tagName) }

            if (!UpdateChecker.shouldCheckNow(storage.lastUpdateCheckAtMs, nowMs, force)) {
                val showRemote = cachedRemote?.takeIf {
                    UpdateChecker.shouldShowPrompt(BuildConfig.VERSION_NAME, it.tagName, storage.lastUpdateDismissedAtMs, nowMs)
                }
                val showTv = cachedTv?.takeIf {
                    UpdateChecker.shouldShowPrompt(tvVersion, it.tagName, storage.lastUpdateDismissedAtMs, nowMs)
                }
                _uiState.value = _uiState.value.copy(remoteUpdate = showRemote, tvUpdate = showTv)
                return@launch
            }

            if (force) {
                _uiState.value = _uiState.value.copy(checkingUpdates = true)
            }
            val remoteUpd = UpdateChecker.checkLatest(client, UpdateChecker.REMOTE_REPO, BuildConfig.VERSION_NAME)
            val tvUpd = UpdateChecker.checkLatest(client, UpdateChecker.TV_REPO, tvVersion)

            storage.lastUpdateCheckAtMs = nowMs
            storage.saveCachedUpdate(isRemote = true, remoteUpd)
            storage.saveCachedUpdate(isRemote = false, tvUpd)

            val showRemote = if (force) remoteUpd else remoteUpd?.takeIf {
                UpdateChecker.shouldShowPrompt(BuildConfig.VERSION_NAME, it.tagName, storage.lastUpdateDismissedAtMs, nowMs)
            }
            val showTv = if (force) tvUpd else tvUpd?.takeIf {
                UpdateChecker.shouldShowPrompt(tvVersion, it.tagName, storage.lastUpdateDismissedAtMs, nowMs)
            }

            _uiState.value = _uiState.value.copy(
                remoteUpdate = showRemote,
                tvUpdate = showTv,
                checkingUpdates = false,
                toastMessage = if (force) {
                    if (remoteUpd != null || tvUpd != null) "نسخه جدید از گیت‌هاب پیدا شد" else "برنامه‌ها به‌روز هستند"
                } else {
                    _uiState.value.toastMessage
                },
            )
        }
    }

    fun dismissUpdatesForWeek() {
        storage.lastUpdateDismissedAtMs = System.currentTimeMillis()
        _uiState.value = _uiState.value.copy(remoteUpdate = null, tvUpdate = null)
    }

    fun startScan() = discovery.startScan()

    fun clearToast() {
        _uiState.value = _uiState.value.copy(toastMessage = null)
    }

    fun showToast(msg: String) {
        _uiState.value = _uiState.value.copy(toastMessage = msg)
    }

    fun toggleOledMode() {
        val next = !_uiState.value.oledMode
        storage.oledMode = next
        _uiState.value = _uiState.value.copy(oledMode = next)
    }

    fun toggleHardwareVolume() {
        val next = !_uiState.value.hardwareVolumeEnabled
        storage.hardwareVolumeEnabled = next
        _uiState.value = _uiState.value.copy(hardwareVolumeEnabled = next)
    }

    fun toggleTouchLock() {
        _uiState.value = _uiState.value.copy(touchLocked = !_uiState.value.touchLocked)
    }

    fun setRemoteMode(mode: RemoteMode) {
        if (_uiState.value.remoteMode == mode) return
        storage.remoteModeKey = mode.key
        _uiState.value = _uiState.value.copy(remoteMode = mode)
    }

    fun pair(rawHost: String, rawPort: String, rawPin: String) {
        val host = RemoteFormatters.normalizeHost(rawHost)
        val port = RemoteFormatters.parsePort(rawPort)
        val pin = rawPin.trim()
        if (host.isBlank() || !RemoteFormatters.isValidPin(pin)) {
            _uiState.value = _uiState.value.copy(connectError = "آدرس و کد ۶ رقمی را کامل وارد کنید")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(pairingBusy = true, connectError = null)
            val deviceName = Build.MODEL?.takeIf { it.isNotBlank() } ?: "گوشی اندروید"
            when (val res = client.pair(host, port, pin, deviceName)) {
                is ApiResult.Success -> {
                    val data = res.data
                    if (data.ok && data.token.isNotBlank()) {
                        val conn = SavedTvConnection(
                            host = host,
                            port = port,
                            token = data.token,
                            tvName = data.tvName.ifBlank { "FreeMovie TV" },
                        )
                        storage.saveConnection(conn)
                        discovery.stopScan()
                        consecutiveFailures = 0
                        RemoteNotificationHelper.clearDisconnected(getApplication())
                        _uiState.value = _uiState.value.copy(
                            connection = conn,
                            savedConnections = storage.loadSavedConnections(),
                            connectionStatus = ConnectionStatus.ONLINE,
                            connectedOnline = true,
                            lastSeenOnlineAtMs = System.currentTimeMillis(),
                            pairingBusy = false,
                            connectError = null,
                            toastMessage = "متصل شد به ${conn.tvName}",
                        )
                        startPolling()
                        loadTrending()
                    } else {
                        _uiState.value = _uiState.value.copy(pairingBusy = false, connectError = "کد ۶ رقمی نادرست است")
                    }
                }
                is ApiResult.Failure -> {
                    _uiState.value = _uiState.value.copy(
                        pairingBusy = false,
                        connectError = if (res.code == 401) "کد ۶ رقمی نادرست است" else "ارتباط با تلویزیون برقرار نشد",
                    )
                }
            }
        }
    }

    fun switchTv(key: String) {
        val conn = storage.setActiveConnection(key) ?: return
        stopPrivateListening()
        consecutiveFailures = 0
        RemoteNotificationHelper.clear(getApplication())
        WidgetEngine.pushOfflineAll(getApplication(), conn.tvName)
        _uiState.value = _uiState.value.copy(
            connection = conn,
            savedConnections = storage.loadSavedConnections(),
            connectionStatus = ConnectionStatus.CHECKING,
            connectedOnline = false,
            tvState = RemoteStateResponse(),
            toastMessage = "سوئیچ به ${conn.tvName}",
        )
        startPolling()
        loadTrending()
    }

    fun removeSavedTv(key: String) {
        storage.removeConnection(key)
        val next = storage.loadConnection()
        consecutiveFailures = 0
        RemoteNotificationHelper.clear(getApplication())
        _uiState.value = _uiState.value.copy(
            connection = next,
            savedConnections = storage.loadSavedConnections(),
            connectionStatus = if (next != null) ConnectionStatus.CHECKING else ConnectionStatus.UNPAIRED,
            connectedOnline = false,
            tvState = RemoteStateResponse(),
        )
        if (next != null) {
            WidgetEngine.pushOfflineAll(getApplication(), next.tvName)
            startPolling()
        } else {
            pollJob?.cancel()
            FreeMovieRemoteWidget.updateAll(getApplication())
        }
    }

    fun disconnect() {
        pollJob?.cancel()
        sleepJob?.cancel()
        stopPrivateListening()
        consecutiveFailures = 0
        storage.clearActiveConnection()
        RemoteNotificationHelper.clear(getApplication())
        _uiState.value = _uiState.value.copy(
            connection = null,
            connectionStatus = ConnectionStatus.UNPAIRED,
            connectedOnline = false,
            tvState = RemoteStateResponse(),
            savedConnections = storage.loadSavedConnections(),
        )
        FreeMovieRemoteWidget.updateAll(getApplication())
        discovery.startScan()
    }

    fun recheckConnectionNow() {
        val conn = _uiState.value.connection ?: return
        if (_uiState.value.connectionStatus != ConnectionStatus.ONLINE) {
            _uiState.value = _uiState.value.copy(connectionStatus = ConnectionStatus.CHECKING)
        }
        viewModelScope.launch {
            refreshStateOnce(conn)
        }
        if (pollJob?.isActive != true) {
            startPolling()
        }
    }

    fun sendDpad(key: String) {
        val conn = _uiState.value.connection ?: return
        viewModelScope.launch { handleAuthFailure(client.sendDpad(conn, key)) }
    }

    fun navigateTv(route: String) {
        val conn = _uiState.value.connection ?: return
        viewModelScope.launch { handleAuthFailure(client.navigate(conn, route)) }
    }

    fun sendText(text: String, submit: Boolean = true, keyAction: String? = null) {
        val conn = _uiState.value.connection ?: return
        if (keyAction == null && text.trim().isEmpty()) return
        viewModelScope.launch {
            val res = client.sendText(conn, text.trim(), submit, keyAction)
            if (res is ApiResult.Success) {
                if (keyAction == null) showToast("متن ارسال شد")
            } else {
                handleAuthFailure(res)
            }
        }
    }

    fun uploadSubtitle(name: String, content: String, slot: String = "primary") {
        val conn = _uiState.value.connection ?: return
        if (content.isBlank()) return
        viewModelScope.launch {
            when (val res = client.uploadSubtitle(conn, name, content, slot)) {
                is ApiResult.Success -> showToast("زیرنویس «$name» روی تلویزیون بارگذاری شد")
                is ApiResult.Failure -> {
                    handleAuthFailure(res)
                    showToast("ارسال زیرنویس ناموفق بود")
                }
            }
        }
    }

    fun playback(
        action: String,
        valueMs: Long? = null,
        valueFloat: Float? = null,
        valueInt: Int? = null,
        valueStr: String? = null,
        subSizeSp: Int? = null,
        subColor: String? = null,
        subBg: String? = null,
        subMargin: Int? = null,
    ) {
        val conn = _uiState.value.connection ?: return
        viewModelScope.launch {
            val res = client.sendPlayback(
                conn,
                RemotePlaybackRequest(
                    action = action,
                    valueMs = valueMs,
                    valueFloat = valueFloat,
                    valueInt = valueInt,
                    valueStr = valueStr,
                    subSizeSp = subSizeSp,
                    subColor = subColor,
                    subBg = subBg,
                    subMargin = subMargin,
                ),
            )
            if (res is ApiResult.Success) {
                refreshStateOnce(conn)
            } else {
                handleAuthFailure(res)
            }
        }
    }

    fun togglePrivateListening() {
        val currentlyActive = _uiState.value.privateListeningActive
        if (currentlyActive) {
            stopPrivateListening()
            playback("mute_toggle")
            showToast("حالت هدفون خاموش شد")
            return
        }
        val np = _uiState.value.tvState.nowPlaying
        if (!np.active || np.url.isBlank()) {
            showToast("ابتدا یک ویدیو روی تلویزیون پخش کنید")
            return
        }
        if (!_uiState.value.tvState.isMuted) {
            playback("mute_toggle")
        }
        privateAudio.start(np.url, np.positionMs, np.isPlaying)
        _uiState.value = _uiState.value.copy(
            privateListeningActive = true,
            toastMessage = "حالت هدفون فعال شد (صدای تلویزیون بی‌صدا)",
        )
    }

    private fun stopPrivateListening() {
        privateAudio.stop()
        _uiState.value = _uiState.value.copy(privateListeningActive = false)
    }

    fun modifyQueue(action: String, id: String = "", item: RemoteQueueItemDto? = null) {
        val conn = _uiState.value.connection ?: return
        viewModelScope.launch {
            when (val res = client.modifyQueue(conn, RemoteQueueModifyRequest(action, id, item))) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        tvState = _uiState.value.tvState.copy(queue = res.data.items),
                        toastMessage = when (action) {
                            "add" -> "به صف پخش اضافه شد"
                            "play_next" -> "در حال پخش آیتم بعدی صف"
                            "clear" -> "صف پخش پاک شد"
                            else -> null
                        },
                    )
                }
                is ApiResult.Failure -> handleAuthFailure(res)
            }
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _uiState.value = _uiState.value.copy(sleepRemainingSec = 0)
            return
        }
        sleepJob = viewModelScope.launch {
            var remaining = minutes * 60
            while (remaining > 0 && isActive) {
                _uiState.value = _uiState.value.copy(sleepRemainingSec = remaining)
                delay(1000L)
                remaining--
            }
            _uiState.value = _uiState.value.copy(sleepRemainingSec = 0)
            playback("pause")
            showToast("تایمر خواب: پخش متوقف شد")
        }
    }

    fun loadTrending() {
        val conn = _uiState.value.connection ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(catalogBusy = true)
            when (val res = client.fetchTrending(conn)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(trending = res.data.items, catalogBusy = false)
                is ApiResult.Failure -> {
                    handleAuthFailure(res)
                    _uiState.value = _uiState.value.copy(catalogBusy = false)
                }
            }
        }
    }

    fun searchCatalog(query: String) {
        val conn = _uiState.value.connection ?: return
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.value = _uiState.value.copy(searchResults = emptyList())
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(catalogBusy = true)
            when (val res = client.searchCatalog(conn, trimmed)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(searchResults = res.data.items, catalogBusy = false)
                is ApiResult.Failure -> {
                    handleAuthFailure(res)
                    _uiState.value = _uiState.value.copy(catalogBusy = false)
                }
            }
        }
    }

    fun openTitleSheet(item: RemoteTitleDto) {
        val conn = _uiState.value.connection ?: return
        _uiState.value = _uiState.value.copy(selectedTitle = item, selectedLinks = null, linksBusy = true)
        viewModelScope.launch {
            when (val res = client.fetchLinks(conn, item.type, item.tmdbId)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(selectedLinks = res.data, linksBusy = false)
                is ApiResult.Failure -> {
                    handleAuthFailure(res)
                    _uiState.value = _uiState.value.copy(linksBusy = false)
                }
            }
        }
    }

    fun closeTitleSheet() {
        _uiState.value = _uiState.value.copy(selectedTitle = null, selectedLinks = null, linksBusy = false)
    }

    fun castDetail(item: RemoteTitleDto) {
        val conn = _uiState.value.connection ?: return
        viewModelScope.launch {
            val res = client.cast(conn, RemoteCastRequest(type = item.type, tmdbId = item.tmdbId, title = item.title))
            if (res is ApiResult.Success) {
                _uiState.value = _uiState.value.copy(selectedTitle = null, toastMessage = "صفحه روی تلویزیون باز شد")
            } else {
                handleAuthFailure(res)
            }
        }
    }

    fun castStream(item: RemoteTitleDto, url: String, season: Int? = null, episode: Int? = null) {
        val conn = _uiState.value.connection ?: return
        viewModelScope.launch {
            val res = client.cast(
                conn,
                RemoteCastRequest(type = item.type, tmdbId = item.tmdbId, title = item.title, url = url, season = season, episode = episode),
            )
            if (res is ApiResult.Success) {
                _uiState.value = _uiState.value.copy(selectedTitle = null, toastMessage = "دستور پخش به تلویزیون ارسال شد")
                delay(500L)
                refreshStateOnce(conn)
            } else {
                handleAuthFailure(res)
            }
        }
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                val conn = _uiState.value.connection ?: break
                refreshStateOnce(conn)
                delay(ConnectionMonitor.pollIntervalMs(_uiState.value.connectionStatus))
            }
        }
    }

    private suspend fun refreshStateOnce(conn: SavedTvConnection) {
        when (val res = client.fetchState(conn)) {
            is ApiResult.Success -> {
                if (_uiState.value.connection?.key != conn.key) return
                val transition = ConnectionMonitor.onSuccess(_uiState.value.connectionStatus)
                consecutiveFailures = transition.consecutiveFailures
                val reconnected = transition.event == ConnectionEvent.RECONNECTED
                _uiState.value = _uiState.value.copy(
                    connectionStatus = transition.status,
                    connectedOnline = true,
                    lastSeenOnlineAtMs = System.currentTimeMillis(),
                    tvState = res.data,
                    toastMessage = if (reconnected) "اتصال به ${conn.tvName} دوباره برقرار شد" else _uiState.value.toastMessage,
                )
                if (reconnected) {
                    RemoteNotificationHelper.clearDisconnected(getApplication())
                }
                FreeMovieRemoteWidget.pushState(getApplication(), res.data, online = true)
                RemoteNotificationHelper.update(getApplication(), res.data)
                if (_uiState.value.privateListeningActive) {
                    val np = res.data.nowPlaying
                    if (np.active && np.url.isNotBlank()) {
                        privateAudio.start(np.url, np.positionMs, np.isPlaying)
                    } else {
                        stopPrivateListening()
                    }
                }
            }
            is ApiResult.Failure -> {
                if (_uiState.value.connection?.key != conn.key) return
                handleAuthFailure(res)
            }
        }
    }

    private fun handleAuthFailure(res: ApiResult<*>) {
        if (res !is ApiResult.Failure) return
        val conn = _uiState.value.connection ?: return
        val transition = ConnectionMonitor.onFailure(
            current = _uiState.value.connectionStatus,
            httpCode = res.code,
            previousFailures = consecutiveFailures,
        )
        consecutiveFailures = transition.consecutiveFailures

        if (transition.event == ConnectionEvent.AUTH_EXPIRED) {
            storage.clearActiveConnection()
            pollJob?.cancel()
            stopPrivateListening()
            RemoteNotificationHelper.clear(getApplication())
            RemoteNotificationHelper.showDisconnected(getApplication(), conn.tvName, authExpired = true)
            FreeMovieRemoteWidget.updateAll(getApplication())
            _uiState.value = _uiState.value.copy(
                connection = null,
                connectionStatus = ConnectionStatus.UNPAIRED,
                connectedOnline = false,
                connectError = "نیاز به اتصال مجدد با کد جدید",
                toastMessage = "اتصال منقضی شد. دوباره با کد جدید متصل شوید",
            )
            return
        }

        // Any network/server failure immediately reflects offline state everywhere.
        stopPrivateListening()
        WidgetEngine.pushOfflineAll(getApplication(), conn.tvName)
        RemoteNotificationHelper.clearPlayback(getApplication())

        val lostNow = transition.event == ConnectionEvent.DISCONNECTED
        _uiState.value = _uiState.value.copy(
            connectionStatus = transition.status,
            connectedOnline = false,
            toastMessage = if (lostNow) "اتصال به ${conn.tvName} قطع شد" else _uiState.value.toastMessage,
        )
        if (lostNow) {
            RemoteNotificationHelper.showDisconnected(getApplication(), conn.tvName, authExpired = false)
        }
    }

    override fun onCleared() {
        super.onCleared()
        discovery.stopScan()
        pollJob?.cancel()
        sleepJob?.cancel()
        privateAudio.stop()
        atvClient.cancelPairing()
    }
}
