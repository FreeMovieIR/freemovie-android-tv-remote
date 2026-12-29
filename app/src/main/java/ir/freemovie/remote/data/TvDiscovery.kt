package ir.freemovie.remote.data

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TvDiscovery(context: Context) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    private val _devices = MutableStateFlow<List<DiscoveredTv>>(emptyList())
    val devices: StateFlow<List<DiscoveredTv>> = _devices.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    fun startScan() {
        stopScan()
        val manager = nsdManager ?: return
        _devices.value = emptyList()
        _scanning.value = true

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                _scanning.value = true
            }

            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType.contains("_freemovie")) {
                    runCatching {
                        manager.resolveService(
                            service,
                            object : NsdManager.ResolveListener {
                                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                    val host = serviceInfo.host?.hostAddress ?: return
                                    val tv = DiscoveredTv(
                                        name = serviceInfo.serviceName.ifBlank { "FreeMovie TV" },
                                        host = host,
                                        port = serviceInfo.port.takeIf { it > 0 } ?: 8765,
                                    )
                                    val current = _devices.value.filterNot { it.host == tv.host && it.port == tv.port }
                                    _devices.value = current + tv
                                }
                            },
                        )
                    }
                }
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                _devices.value = _devices.value.filterNot { it.name == service.serviceName }
            }

            override fun onDiscoveryStopped(serviceType: String) {
                _scanning.value = false
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                _scanning.value = false
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                _scanning.value = false
            }
        }
        discoveryListener = listener
        runCatching {
            manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            _scanning.value = false
        }
    }

    fun stopScan() {
        val listener = discoveryListener ?: return
        discoveryListener = null
        _scanning.value = false
        runCatching { nsdManager?.stopServiceDiscovery(listener) }
    }

    companion object {
        const val SERVICE_TYPE = "_freemovie._tcp."
    }
}
