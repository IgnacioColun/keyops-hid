package dev.keyops.hid.hid

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppQosSettings
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.keyops.hid.model.BondedHost
import dev.keyops.hid.model.ConnectionStatus
import dev.keyops.hid.model.LedState
import dev.keyops.hid.model.LogSeverity
import dev.keyops.hid.model.TransportType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.Executors

/**
 * Native Android 9+ (API 28+) Bluetooth HID Keyboard using BluetoothHidDevice.
 * Works without root privileges.
 */
class BluetoothHidTransport(
    private val context: Context,
    private val onLog: (source: String, msg: String, severity: LogSeverity) -> Unit
) : HidTransport {

    override val type: TransportType = TransportType.BLUETOOTH_HID

    private val _state = MutableStateFlow(
        TransportSnapshot(
            type = TransportType.BLUETOOTH_HID,
            status = ConnectionStatus.DISCONNECTED,
            endpointLabel = "BT HID inactivo"
        )
    )
    override val state: StateFlow<TransportSnapshot> = _state.asStateFlow()

    private val _bondedHosts = MutableStateFlow<List<BondedHost>>(emptyList())
    val bondedHosts: StateFlow<List<BondedHost>> = _bondedHosts.asStateFlow()

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(BluetoothManager::class.java)
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val callbackExecutor = Executors.newSingleThreadExecutor()

    @Volatile
    private var hidDevice: BluetoothHidDevice? = null

    @Volatile
    private var activeHost: BluetoothDevice? = null

    @Volatile
    private var isAppRegistered: Boolean = false

    private var proxyReadyDeferred: CompletableDeferred<Boolean>? = null
    private var appRegisteredDeferred: CompletableDeferred<Boolean>? = null

    fun hasRequiredPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun refreshBondedHosts() {
        val adapter = bluetoothAdapter
        if (adapter == null || !hasRequiredPermissions()) {
            _bondedHosts.value = emptyList()
            return
        }
        val connectedAddr = activeHost?.address
        _bondedHosts.value = adapter.bondedDevices
            .orEmpty()
            .map { dev ->
                BondedHost(
                    name = dev.name?.takeIf { it.isNotBlank() } ?: "Dispositivo BT",
                    address = dev.address,
                    isConnected = dev.address == connectedAddr &&
                        _state.value.status == ConnectionStatus.CONNECTED
                )
            }
            .sortedByDescending { it.isConnected }
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            hidDevice = proxy as? BluetoothHidDevice
            onLog("BT-HID", "Proxy BluetoothHidDevice enlazado", LogSeverity.INFO)
            proxyReadyDeferred?.complete(hidDevice != null)
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            hidDevice = null
            activeHost = null
            isAppRegistered = false
            _state.value = TransportSnapshot(
                type = TransportType.BLUETOOTH_HID,
                status = ConnectionStatus.DISCONNECTED,
                endpointLabel = "Servicio BT desconectado"
            )
            onLog("BT-HID", "Servicio BluetoothHidDevice desconectado", LogSeverity.WARN)
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        @SuppressLint("MissingPermission")
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            isAppRegistered = registered
            onLog(
                "BT-HID",
                if (registered) "Perfil HID SDP registrado (Teclado Boot)" else "Perfil HID anulado",
                if (registered) LogSeverity.SUCCESS else LogSeverity.WARN
            )
            appRegisteredDeferred?.complete(registered)

            if (registered && pluggedDevice != null) {
                activeHost = pluggedDevice
            }
            if (registered && _state.value.status != ConnectionStatus.CONNECTED) {
                _state.value = _state.value.copy(
                    status = ConnectionStatus.ADVERTISING,
                    endpointLabel = "Listo para emparejar / conectar"
                )
            }
            refreshBondedHosts()
        }

        @SuppressLint("MissingPermission")
        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            val devName = if (hasRequiredPermissions()) {
                device.name?.takeIf { it.isNotBlank() } ?: device.address
            } else {
                device.address
            }
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    activeHost = device
                    _state.value = TransportSnapshot(
                        type = TransportType.BLUETOOTH_HID,
                        status = ConnectionStatus.CONNECTED,
                        endpointLabel = devName
                    )
                    onLog("BT-HID", "Host conectado: $devName (${device.address})", LogSeverity.SUCCESS)
                }

                BluetoothProfile.STATE_CONNECTING -> {
                    _state.value = _state.value.copy(
                        status = ConnectionStatus.CONNECTING,
                        endpointLabel = "Conectando a $devName..."
                    )
                    onLog("BT-HID", "Negociando HID con $devName...", LogSeverity.INFO)
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    if (activeHost?.address == device.address) {
                        activeHost = null
                    }
                    _state.value = TransportSnapshot(
                        type = TransportType.BLUETOOTH_HID,
                        status = if (isAppRegistered) ConnectionStatus.ADVERTISING else ConnectionStatus.DISCONNECTED,
                        endpointLabel = if (isAppRegistered) "Esperando host ($devName desconectado)" else "Desconectado"
                    )
                    onLog("BT-HID", "Host desconectado: $devName", LogSeverity.WARN)
                }
            }
            refreshBondedHosts()
        }

        @SuppressLint("MissingPermission")
        override fun onGetReport(device: BluetoothDevice, type: Byte, id: Byte, bufferSize: Int) {
            val proxy = hidDevice ?: return
            if (!hasRequiredPermissions()) return
            try {
                if (type == BluetoothHidDevice.REPORT_TYPE_INPUT) {
                    val empty = if (id.toInt() == HidDescriptors.BT_MOUSE_REPORT_ID) {
                        ByteArray(4)
                    } else {
                        HidDescriptors.releaseReport()
                    }
                    proxy.replyReport(device, type, id, empty)
                } else {
                    proxy.reportError(device, BluetoothHidDevice.ERROR_RSP_UNSUPPORTED_REQ)
                }
            } catch (e: SecurityException) {
                onLog("BT-HID", "Error onGetReport: ${e.message}", LogSeverity.ERROR)
            }
        }

        override fun onSetReport(device: BluetoothDevice, type: Byte, id: Byte, data: ByteArray?) {
            updateLedState(data)
        }

        override fun onInterruptData(device: BluetoothDevice, reportId: Byte, data: ByteArray?) {
            updateLedState(data)
        }

        override fun onSetProtocol(device: BluetoothDevice, protocol: Byte) {
            onLog("BT-HID", "Protocolo HID negociado: $protocol", LogSeverity.INFO)
        }
    }

    private fun updateLedState(data: ByteArray?) {
        if (data == null || data.isEmpty()) return
        val bits = data[0].toInt() and 0xFF
        _state.value = _state.value.copy(
            ledState = LedState(
                numLock = (bits and 0x01) != 0,
                capsLock = (bits and 0x02) != 0,
                scrollLock = (bits and 0x04) != 0
            )
        )
    }

    @SuppressLint("MissingPermission")
    override suspend fun initialize(): Boolean {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _state.value = TransportSnapshot(
                type = TransportType.BLUETOOTH_HID,
                status = ConnectionStatus.ERROR,
                endpointLabel = "Sin adaptador Bluetooth",
                lastError = "Este dispositivo no tiene hardware Bluetooth"
            )
            return false
        }
        if (!hasRequiredPermissions()) {
            _state.value = TransportSnapshot(
                type = TransportType.BLUETOOTH_HID,
                status = ConnectionStatus.ERROR,
                endpointLabel = "Faltan permisos Bluetooth",
                lastError = "Concede permisos de dispositivos cercanos / Bluetooth"
            )
            return false
        }
        if (!adapter.isEnabled) {
            _state.value = TransportSnapshot(
                type = TransportType.BLUETOOTH_HID,
                status = ConnectionStatus.ERROR,
                endpointLabel = "Bluetooth apagado",
                lastError = "Activa Bluetooth en el teléfono"
            )
            return false
        }

        refreshBondedHosts()

        if (hidDevice == null) {
            _state.value = _state.value.copy(
                status = ConnectionStatus.INITIALIZING,
                endpointLabel = "Obteniendo perfil HID..."
            )
            val deferred = CompletableDeferred<Boolean>()
            proxyReadyDeferred = deferred
            val requested = adapter.getProfileProxy(context, profileListener, BluetoothProfile.HID_DEVICE)
            if (!requested) {
                _state.value = TransportSnapshot(
                    type = TransportType.BLUETOOTH_HID,
                    status = ConnectionStatus.ERROR,
                    endpointLabel = "Perfil HID no soportado",
                    lastError = "El stack Bluetooth no expuso BluetoothHidDevice"
                )
                return false
            }
            val gotProxy = withTimeoutOrNull(4500L) { deferred.await() } ?: false
            if (!gotProxy || hidDevice == null) {
                _state.value = TransportSnapshot(
                    type = TransportType.BLUETOOTH_HID,
                    status = ConnectionStatus.ERROR,
                    endpointLabel = "Timeout perfil HID",
                    lastError = "No se pudo enlazar con BluetoothHidDevice"
                )
                return false
            }
        }

        if (!isAppRegistered) {
            val regDeferred = CompletableDeferred<Boolean>()
            appRegisteredDeferred = regDeferred

            val sdp = BluetoothHidDeviceAppSdpSettings(
                "GhostKey HID",
                "GhostKey Emergency Keyboard & Touchpad",
                "GhostKey",
                BluetoothHidDevice.SUBCLASS1_COMBO,
                HidDescriptors.BLUETOOTH_COMBO_DESCRIPTOR
            )
            val outQos = BluetoothHidDeviceAppQosSettings(
                BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT,
                800,
                9,
                0,
                11250,
                BluetoothHidDeviceAppQosSettings.MAX
            )
            val ok = try {
                hidDevice?.registerApp(sdp, null, outQos, callbackExecutor, hidCallback) ?: false
            } catch (e: SecurityException) {
                onLog("BT-HID", "SecurityException registerApp: ${e.message}", LogSeverity.ERROR)
                false
            }
            if (!ok) {
                _state.value = TransportSnapshot(
                    type = TransportType.BLUETOOTH_HID,
                    status = ConnectionStatus.ERROR,
                    endpointLabel = "Fallo registro SDP HID",
                    lastError = "registerApp devolvió false"
                )
                return false
            }
            val regResult = withTimeoutOrNull(4500L) { regDeferred.await() } ?: false
            if (!regResult) return false
        }

        return true
    }

    @SuppressLint("MissingPermission")
    suspend fun connectToHost(address: String): Boolean {
        if (!initialize()) return false
        val proxy = hidDevice ?: return false
        val device = bluetoothAdapter?.bondedDevices?.firstOrNull { it.address == address }
        if (device == null) {
            onLog("BT-HID", "Host $address no está emparejado", LogSeverity.ERROR)
            return false
        }
        return try {
            _state.value = _state.value.copy(
                status = ConnectionStatus.CONNECTING,
                endpointLabel = "Conectando a ${device.name ?: address}..."
            )
            val initiated = proxy.connect(device)
            if (!initiated) {
                onLog("BT-HID", "El stack rechazó connect() a $address", LogSeverity.WARN)
            }
            initiated
        } catch (e: SecurityException) {
            onLog("BT-HID", "Permiso denegado al conectar: ${e.message}", LogSeverity.ERROR)
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnectHost() {
        val proxy = hidDevice ?: return
        val host = activeHost ?: return
        if (!hasRequiredPermissions()) return
        try {
            proxy.disconnect(host)
        } catch (e: SecurityException) {
            onLog("BT-HID", "Error al desconectar: ${e.message}", LogSeverity.WARN)
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun sendReport(report8Bytes: ByteArray): Boolean {
        val proxy = hidDevice ?: return false
        val host = activeHost ?: return false
        if (!hasRequiredPermissions()) return false
        return try {
            proxy.sendReport(host, HidDescriptors.BT_REPORT_ID, report8Bytes)
        } catch (e: SecurityException) {
            onLog("BT-HID", "SecurityException sendReport: ${e.message}", LogSeverity.ERROR)
            false
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun sendMouseReport(report4Bytes: ByteArray): Boolean {
        val proxy = hidDevice ?: return false
        val host = activeHost ?: return false
        if (!hasRequiredPermissions()) return false
        return try {
            proxy.sendReport(host, HidDescriptors.BT_MOUSE_REPORT_ID, report4Bytes)
        } catch (_: SecurityException) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    override fun disconnect() {
        val proxy = hidDevice
        if (proxy != null && hasRequiredPermissions()) {
            try {
                activeHost?.let { proxy.disconnect(it) }
                if (isAppRegistered) {
                    proxy.unregisterApp()
                }
                bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, proxy)
            } catch (_: Exception) {
            }
        }
        hidDevice = null
        activeHost = null
        isAppRegistered = false
        _state.value = TransportSnapshot(
            type = TransportType.BLUETOOTH_HID,
            status = ConnectionStatus.DISCONNECTED,
            endpointLabel = "BT HID cerrado"
        )
        refreshBondedHosts()
    }
}
