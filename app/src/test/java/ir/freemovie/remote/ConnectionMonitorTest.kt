package ir.freemovie.remote

import ir.freemovie.remote.data.ConnectionEvent
import ir.freemovie.remote.data.ConnectionMonitor
import ir.freemovie.remote.data.ConnectionStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectionMonitorTest {
    @Test
    fun `initial checking to online does not emit reconnect event`() {
        val t = ConnectionMonitor.onSuccess(ConnectionStatus.CHECKING)
        assertEquals(ConnectionStatus.ONLINE, t.status)
        assertEquals(ConnectionEvent.NONE, t.event)
        assertEquals(0, t.consecutiveFailures)
    }

    @Test
    fun `online to failure emits disconnected once and subsequent failures stay silent`() {
        val first = ConnectionMonitor.onFailure(
            current = ConnectionStatus.ONLINE,
            httpCode = -1,
            previousFailures = 0,
        )
        assertEquals(ConnectionStatus.OFFLINE, first.status)
        assertEquals(ConnectionEvent.DISCONNECTED, first.event)
        assertEquals(1, first.consecutiveFailures)

        val second = ConnectionMonitor.onFailure(
            current = first.status,
            httpCode = -1,
            previousFailures = first.consecutiveFailures,
        )
        assertEquals(ConnectionStatus.OFFLINE, second.status)
        assertEquals(ConnectionEvent.NONE, second.event)
        assertEquals(2, second.consecutiveFailures)
    }

    @Test
    fun `offline to success emits reconnected and resets failure counter`() {
        val t = ConnectionMonitor.onSuccess(ConnectionStatus.OFFLINE)
        assertEquals(ConnectionStatus.ONLINE, t.status)
        assertEquals(ConnectionEvent.RECONNECTED, t.event)
        assertEquals(0, t.consecutiveFailures)
    }

    @Test
    fun `401 failure always emits auth expired and moves to unpaired`() {
        val t = ConnectionMonitor.onFailure(
            current = ConnectionStatus.ONLINE,
            httpCode = 401,
            previousFailures = 0,
        )
        assertEquals(ConnectionStatus.UNPAIRED, t.status)
        assertEquals(ConnectionEvent.AUTH_EXPIRED, t.event)
        assertEquals(0, t.consecutiveFailures)
    }

    @Test
    fun `poll intervals keep checking continuously`() {
        assertEquals(1_500L, ConnectionMonitor.pollIntervalMs(ConnectionStatus.ONLINE))
        assertEquals(1_500L, ConnectionMonitor.pollIntervalMs(ConnectionStatus.CHECKING))
        assertEquals(2_500L, ConnectionMonitor.pollIntervalMs(ConnectionStatus.OFFLINE))
    }
}
