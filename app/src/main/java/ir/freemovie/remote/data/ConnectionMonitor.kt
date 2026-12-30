package ir.freemovie.remote.data

enum class ConnectionStatus {
    UNPAIRED,
    CHECKING,
    ONLINE,
    OFFLINE,
}

enum class ConnectionEvent {
    NONE,
    DISCONNECTED,
    RECONNECTED,
    AUTH_EXPIRED,
}

data class ConnectionTransition(
    val status: ConnectionStatus,
    val event: ConnectionEvent,
    val consecutiveFailures: Int,
)

/**
 * Pure state-machine for tracking LAN TV reachability and emitting
 * edge-triggered disconnect/reconnect notifications without spamming the user.
 */
object ConnectionMonitor {
    const val POLL_INTERVAL_ONLINE_MS = 1_500L
    const val POLL_INTERVAL_CHECKING_MS = 1_500L
    const val POLL_INTERVAL_OFFLINE_MS = 2_500L

    fun pollIntervalMs(status: ConnectionStatus): Long = when (status) {
        ConnectionStatus.ONLINE -> POLL_INTERVAL_ONLINE_MS
        ConnectionStatus.CHECKING -> POLL_INTERVAL_CHECKING_MS
        ConnectionStatus.OFFLINE -> POLL_INTERVAL_OFFLINE_MS
        ConnectionStatus.UNPAIRED -> POLL_INTERVAL_OFFLINE_MS
    }

    fun onSuccess(current: ConnectionStatus): ConnectionTransition {
        val event = if (current == ConnectionStatus.OFFLINE) {
            ConnectionEvent.RECONNECTED
        } else {
            ConnectionEvent.NONE
        }
        return ConnectionTransition(
            status = ConnectionStatus.ONLINE,
            event = event,
            consecutiveFailures = 0,
        )
    }

    fun onFailure(
        current: ConnectionStatus,
        httpCode: Int,
        previousFailures: Int,
    ): ConnectionTransition {
        if (httpCode == 401) {
            return ConnectionTransition(
                status = ConnectionStatus.UNPAIRED,
                event = ConnectionEvent.AUTH_EXPIRED,
                consecutiveFailures = 0,
            )
        }
        val nextFailures = (previousFailures + 1).coerceAtLeast(1)
        val event = if (current == ConnectionStatus.ONLINE) {
            ConnectionEvent.DISCONNECTED
        } else {
            ConnectionEvent.NONE
        }
        return ConnectionTransition(
            status = ConnectionStatus.OFFLINE,
            event = event,
            consecutiveFailures = nextFailures,
        )
    }
}
