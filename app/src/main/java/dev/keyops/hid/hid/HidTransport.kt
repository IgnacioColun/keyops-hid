package dev.keyops.hid.hid

import dev.keyops.hid.model.ConnectionStatus
import dev.keyops.hid.model.LedState
import dev.keyops.hid.model.TransportType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TransportSnapshot(
    val type: TransportType,
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val endpointLabel: String = "Desconectado",
    val lastError: String? = null,
    val ledState: LedState = LedState()
)

interface HidTransport {
    val type: TransportType
    val state: StateFlow<TransportSnapshot>

    suspend fun initialize(): Boolean
    suspend fun sendReport(report8Bytes: ByteArray): Boolean
    suspend fun sendMouseReport(report4Bytes: ByteArray): Boolean = false
    suspend fun releaseAll(): Boolean = sendReport(HidDescriptors.releaseReport())
    fun disconnect()
}

/**
 * Local dry-run transport so technicians can validate scripts, keyboard layouts,
 * touchpad controls, delays, and HID frame hex output without an external host attached.
 */
class SimulatorHidTransport : HidTransport {
    override val type: TransportType = TransportType.SIMULATOR

    private val _state = MutableStateFlow(
        TransportSnapshot(
            type = TransportType.SIMULATOR,
            status = ConnectionStatus.CONNECTED,
            endpointLabel = "Simulador Local"
        )
    )
    override val state: StateFlow<TransportSnapshot> = _state.asStateFlow()

    override suspend fun initialize(): Boolean {
        _state.value = TransportSnapshot(
            type = TransportType.SIMULATOR,
            status = ConnectionStatus.CONNECTED,
            endpointLabel = "Simulador Local"
        )
        return true
    }

    override suspend fun sendReport(report8Bytes: ByteArray): Boolean {
        delay(1)
        return true
    }

    override suspend fun sendMouseReport(report4Bytes: ByteArray): Boolean = true

    override fun disconnect() {
        _state.value = TransportSnapshot(
            type = TransportType.SIMULATOR,
            status = ConnectionStatus.DISCONNECTED,
            endpointLabel = "Simulador detenido"
        )
    }
}
