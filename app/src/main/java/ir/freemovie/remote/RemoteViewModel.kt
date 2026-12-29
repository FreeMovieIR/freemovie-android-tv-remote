package ir.freemovie.remote

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.freemovie.remote.data.ApiResult
import ir.freemovie.remote.data.DiscoveredTv
import ir.freemovie.remote.data.RemoteClient
import ir.freemovie.remote.data.RemoteFormatters
import ir.freemovie.remote.data.RemoteLinksResponse
import ir.freemovie.remote.data.RemotePlaybackRequest
import ir.freemovie.remote.data.RemoteStateResponse
import ir.freemovie.remote.data.RemoteStorage
import ir.freemovie.remote.data.RemoteTitleDto
import ir.freemovie.remote.data.SavedTvConnection
import ir.freemovie.remote.data.TvDiscovery
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class RemoteUiState(
    val connection: SavedTvConnection? = null,
    val connectedOnline: Boolean = false,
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
)

class RemoteViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = RemoteStorage(application)
    private val client = RemoteClient()
    private val discovery = TvDiscovery(application)

    private val _uiState = MutableStateFlow(RemoteUiState(connection = storage.loadConnection()))
    val uiState: StateFlow<RemoteUiState> = _uiState.asStateFlow()

    private var pollJob: Job? = null
    private var sleepJob: Job? = null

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
        if (_uiState.value.connection != null) {
            startPolling()
            loadTrending()
        } else {
            discovery.startScan()
        }
    }

    fun startScan() = discovery.startScan()

    fun clearToast() {
        _uiState.value = _uiState.value.copy(toastMessage = null)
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
                        _uiState.value = _uiState.value.copy(
                            connection = conn,
                            connectedOnline = true,
                            pairingBusy = false,
                            connectError = null,
                            toastMessage = "متصل شد به ${conn.tvName}",
                        )
                        startPolling()
                        loadTrending()
                    } else {
                        _uiState.value = _uiState.value.copy(
                            pairingBusy = false,
                            connectError = "کد ۶ رقمی نادرست است",
                        )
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

    fun disconnect() {
        pollJob?.cancel()
        sleepJob?.cancel()
        storage.clearConnection()
        _uiState.value = RemoteUiState(discoveredTvs = _uiState.value.discoveredTvs)
        discovery.startScan()
    }

    fun sendDpad(key: String) {
        val conn = _uiState.value.connection ?: return
        viewModelScope.launch {
            handleAuthFailure(client.sendDpad(conn, key))
        }
    }

    fun navigateTv(route: String) {
        val conn = _uiState.value.connection ?: return
        viewModelScope.launch {
            handleAuthFailure(client.navigate(conn, route))
        }
    }

    fun sendText(text: String, submit: Boolean = true) {
        val conn = _uiState.value.connection ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val res = client.sendText(conn, trimmed, submit)
            if (res is ApiResult.Success) {
                _uiState.value = _uiState.value.copy(toastMessage = "متن ارسال شد")
            } else {
                handleAuthFailure(res)
            }
        }
    }

    fun playback(action: String, valueMs: Long? = null, valueFloat: Float? = null, valueInt: Int? = null) {
        val conn = _uiState.value.connection ?: return
        viewModelScope.launch {
            val res = client.sendPlayback(conn, RemotePlaybackRequest(action, valueMs, valueFloat, valueInt))
            if (res is ApiResult.Success) {
                refreshStateOnce(conn)
            } else {
                handleAuthFailure(res)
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
            _uiState.value = _uiState.value.copy(toastMessage = "تایمر خواب: پخش متوقف شد")
        }
    }

    fun loadTrending() {
        val conn = _uiState.value.connection ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(catalogBusy = true)
            when (val res = client.fetchTrending(conn)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    trending = res.data.items,
                    catalogBusy = false,
                )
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
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    searchResults = res.data.items,
                    catalogBusy = false,
                )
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
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    selectedLinks = res.data,
                    linksBusy = false,
                )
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
            val res = client.cast(
                conn,
                ir.freemovie.remote.data.RemoteCastRequest(
                    type = item.type,
                    tmdbId = item.tmdbId,
                    title = item.title,
                ),
            )
            if (res is ApiResult.Success) {
                _uiState.value = _uiState.value.copy(
                    selectedTitle = null,
                    toastMessage = "صفحه روی تلویزیون باز شد",
                )
            } else {
                handleAuthFailure(res)
            }
        }
    }

    fun castStream(
        item: RemoteTitleDto,
        url: String,
        season: Int? = null,
        episode: Int? = null,
    ) {
        val conn = _uiState.value.connection ?: return
        viewModelScope.launch {
            val res = client.cast(
                conn,
                ir.freemovie.remote.data.RemoteCastRequest(
                    type = item.type,
                    tmdbId = item.tmdbId,
                    title = item.title,
                    url = url,
                    season = season,
                    episode = episode,
                ),
            )
            if (res is ApiResult.Success) {
                _uiState.value = _uiState.value.copy(
                    selectedTitle = null,
                    toastMessage = "دستور پخش به تلویزیون ارسال شد",
                )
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
                delay(1200L)
            }
        }
    }

    private suspend fun refreshStateOnce(conn: SavedTvConnection) {
        when (val res = client.fetchState(conn)) {
            is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                connectedOnline = true,
                tvState = res.data,
            )
            is ApiResult.Failure -> {
                if (res.code == 401) {
                    handleAuthFailure(res)
                } else {
                    _uiState.value = _uiState.value.copy(connectedOnline = false)
                }
            }
        }
    }

    private fun handleAuthFailure(res: ApiResult<*>) {
        if (res is ApiResult.Failure && res.code == 401) {
            storage.clearConnection()
            pollJob?.cancel()
            _uiState.value = _uiState.value.copy(
                connection = null,
                connectedOnline = false,
                connectError = "نیاز به اتصال مجدد با کد جدید",
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        discovery.stopScan()
        pollJob?.cancel()
        sleepJob?.cancel()
    }
}
