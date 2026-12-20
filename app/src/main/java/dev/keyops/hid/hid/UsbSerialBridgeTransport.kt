package dev.keyops.hid.hid

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.core.content.ContextCompat
import dev.keyops.hid.model.ConnectionStatus
import dev.keyops.hid.model.LogSeverity
import dev.keyops.hid.model.SerialBridgeProtocol
import dev.keyops.hid.model.TransportType
import dev.keyops.hid.model.UsbSerialDeviceInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.charset.StandardCharsets

/**
 * Non-root USB-OTG Serial-to-HID bridge transport using Android UsbManager.
 * Supports CH9329 hardware modules (Keyboard + Relative Mouse) and DIY RP2040/ESP32-S3
 * CDC-ACM bridges, with automatic USB-OTG hot-plug attach/detach detection.
 */
class UsbSerialBridgeTransport(
    private val context: Context,
    private val onLog: (source: String, msg: String, severity: LogSeverity) -> Unit,
    private val onUsbAttached: (deviceId: Int) -> Unit = {}
) : HidTransport {

    companion object {
        const val ACTION_USB_PERMISSION = "dev.keyops.hid.USB_PERMISSION"

        private const val VID_QINHENG_CH340 = 0x1A86
        private const val VID_SILABS_CP210X = 0x10C4
        private const val VID_FTDI = 0x0403
        private const val VID_PROLIFIC = 0x067B
        private const val VID_RASPBERRY_PI = 0x2E8A
        private const val VID_ESPRESSIF = 0x303A
        private const val VID_ARDUINO = 0x2341

        /**
         * 14-byte WCH CH9329 CMD_SEND_KB_GENERAL_DATA frame.
         */
        fun buildCh9329KeyboardFrame(report8Bytes: ByteArray): ByteArray {
            require(report8Bytes.size == 8) { "HID boot report must be exactly 8 bytes" }
            val packet = ByteArray(14)
            packet[0] = 0x57.toByte()
            packet[1] = 0xAB.toByte()
            packet[2] = 0x00
            packet[3] = 0x02
            packet[4] = 0x08
            System.arraycopy(report8Bytes, 0, packet, 5, 8)
            packet[13] = checksum13(packet, 13)
            return packet
        }

        /**
         * 11-byte WCH CH9329 CMD_SEND_MS_REL_DATA frame:
         * 0x57 0xAB 0x00 0x05 0x05 0x01 [buttons] [dx] [dy] [wheel] [checksum]
         */
        fun buildCh9329MouseFrame(report4Bytes: ByteArray): ByteArray {
            require(report4Bytes.size == 4) { "Mouse report must be exactly 4 bytes" }
            val packet = ByteArray(11)
            packet[0] = 0x57.toByte()
            packet[1] = 0xAB.toByte()
            packet[2] = 0x00
            packet[3] = 0x05
            packet[4] = 0x05
            packet[5] = 0x01
            System.arraycopy(report4Bytes, 0, packet, 6, 4)
            packet[10] = checksum13(packet, 10)
            return packet
        }

        private fun checksum13(packet: ByteArray, len: Int): Byte {
            var sum = 0
            for (i in 0 until len) {
                sum += packet[i].toInt() and 0xFF
            }
            return (sum and 0xFF).toByte()
        }

        fun buildKeyOpsCdcLine(report8Bytes: ByteArray): ByteArray {
            require(report8Bytes.size == 8) { "HID boot report must be exactly 8 bytes" }
            val mod = report8Bytes[0].toInt() and 0xFF
            val k1 = report8Bytes[2].toInt() and 0xFF
            return ("H:%02X,%02X\n".format(mod, k1)).toByteArray(StandardCharsets.US_ASCII)
        }

        fun buildKeyOpsCdcMouseLine(report4Bytes: ByteArray): ByteArray {
            require(report4Bytes.size == 4) { "Mouse report must be exactly 4 bytes" }
            val btn = report4Bytes[0].toInt() and 0x07
            val dx = report4Bytes[1].toInt()
            val dy = report4Bytes[2].toInt()
            val wheel = report4Bytes[3].toInt()
            return ("M:$btn,$dx,$dy,$wheel\n").toByteArray(StandardCharsets.US_ASCII)
        }
    }

    override val type: TransportType = TransportType.USB_SERIAL_BRIDGE

    private val _state = MutableStateFlow(
        TransportSnapshot(
            type = TransportType.USB_SERIAL_BRIDGE,
            status = ConnectionStatus.DISCONNECTED,
            endpointLabel = "Sin adaptador USB-OTG"
        )
    )
    override val state: StateFlow<TransportSnapshot> = _state.asStateFlow()

    private val _devices = MutableStateFlow<List<UsbSerialDeviceInfo>>(emptyList())
    val devices: StateFlow<List<UsbSerialDeviceInfo>> = _devices.asStateFlow()

    @Volatile
    var protocol: SerialBridgeProtocol = SerialBridgeProtocol.CH9329

    @Volatile
    var baudRate: Int = 9600

    private val usbManager: UsbManager? = context.getSystemService(UsbManager::class.java)
    private var connection: UsbDeviceConnection? = null
    private var claimedInterface: UsbInterface? = null
    private var bulkOutEndpoint: UsbEndpoint? = null
    private var permissionDeferred: CompletableDeferred<Boolean>? = null
    private var receiverRegistered = false
    private var activeDeviceId: Int? = null

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                ACTION_USB_PERMISSION -> {
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    permissionDeferred?.complete(granted)
                }

                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    val dev = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }
                    scanDevices()
                    if (dev != null) {
                        onLog(
                            "USB-OTG",
                            "Adaptador conectado: ${dev.productName ?: identifyChip(dev.vendorId)}",
                            LogSeverity.INFO
                        )
                        onUsbAttached(dev.deviceId)
                    }
                }

                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val dev = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }
                    if (dev != null && dev.deviceId == activeDeviceId) {
                        disconnect()
                        onLog("USB-OTG", "Adaptador USB-OTG desconectado", LogSeverity.WARN)
                    }
                    scanDevices()
                }
            }
        }
    }

    init {
        ensureReceiverRegistered()
    }

    fun scanDevices(): List<UsbSerialDeviceInfo> {
        val mgr = usbManager ?: return emptyList()
        val list = mgr.deviceList.values.map { dev ->
            UsbSerialDeviceInfo(
                deviceId = dev.deviceId,
                productName = dev.productName?.takeIf { it.isNotBlank() } ?: "USB Serial #${dev.deviceId}",
                vendorId = dev.vendorId,
                productId = dev.productId,
                chipHint = identifyChip(dev.vendorId),
                hasPermission = mgr.hasPermission(dev)
            )
        }
        _devices.value = list
        return list
    }

    private fun identifyChip(vid: Int): String = when (vid) {
        VID_QINHENG_CH340 -> "CH340 / CH9329"
        VID_SILABS_CP210X -> "CP210x UART"
        VID_FTDI -> "FTDI FT232"
        VID_PROLIFIC -> "PL2303"
        VID_RASPBERRY_PI -> "RP2040 CDC"
        VID_ESPRESSIF -> "ESP32-S3 CDC"
        VID_ARDUINO -> "Arduino CDC"
        else -> "USB CDC/Bulk"
    }

    override suspend fun initialize(): Boolean {
        val scanned = scanDevices()
        val first = scanned.firstOrNull()
        if (first == null) {
            _state.value = TransportSnapshot(
                type = TransportType.USB_SERIAL_BRIDGE,
                status = ConnectionStatus.ERROR,
                endpointLabel = "No hay puente USB-OTG",
                lastError = "Conecta un adaptador CH9329 o RP2040/ESP32 por USB-OTG"
            )
            return false
        }
        return connectDevice(first.deviceId)
    }

    suspend fun connectDevice(deviceId: Int): Boolean = withContext(Dispatchers.IO) {
        disconnect()
        val mgr = usbManager ?: return@withContext false
        val device = mgr.deviceList.values.firstOrNull { it.deviceId == deviceId }
        if (device == null) {
            onLog("USB-OTG", "Dispositivo #$deviceId no encontrado", LogSeverity.ERROR)
            return@withContext false
        }

        if (!mgr.hasPermission(device)) {
            val granted = requestUsbPermission(mgr, device)
            if (!granted) {
                _state.value = TransportSnapshot(
                    type = TransportType.USB_SERIAL_BRIDGE,
                    status = ConnectionStatus.ERROR,
                    endpointLabel = "Permiso USB denegado",
                    lastError = "El usuario rechazó el acceso USB"
                )
                return@withContext false
            }
        }

        val (iface, outEp) = findBulkOutEndpoint(device)
        if (iface == null || outEp == null) {
            _state.value = TransportSnapshot(
                type = TransportType.USB_SERIAL_BRIDGE,
                status = ConnectionStatus.ERROR,
                endpointLabel = "Sin endpoint Bulk OUT",
                lastError = "El dispositivo USB no expone interfaz serial/CDC"
            )
            return@withContext false
        }

        val conn = mgr.openDevice(device)
        if (conn == null || !conn.claimInterface(iface, true)) {
            conn?.close()
            _state.value = TransportSnapshot(
                type = TransportType.USB_SERIAL_BRIDGE,
                status = ConnectionStatus.ERROR,
                endpointLabel = "No se pudo reclamar interfaz",
                lastError = "claimInterface falló"
            )
            return@withContext false
        }

        configureUartLine(conn, device, iface)
        connection = conn
        claimedInterface = iface
        bulkOutEndpoint = outEp
        activeDeviceId = device.deviceId

        val label = "${device.productName ?: identifyChip(device.vendorId)} (${protocol.code})"
        _state.value = TransportSnapshot(
            type = TransportType.USB_SERIAL_BRIDGE,
            status = ConnectionStatus.CONNECTED,
            endpointLabel = label
        )
        onLog("USB-OTG", "Puente conectado: $label @ $baudRate baud", LogSeverity.SUCCESS)
        scanDevices()
        true
    }

    private suspend fun requestUsbPermission(mgr: UsbManager, device: UsbDevice): Boolean {
        ensureReceiverRegistered()
        val deferred = CompletableDeferred<Boolean>()
        permissionDeferred = deferred

        val intent = Intent(ACTION_USB_PERMISSION).apply {
            setPackage(context.packageName)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val pendingIntent = PendingIntent.getBroadcast(context, device.deviceId, intent, flags)
        mgr.requestPermission(device, pendingIntent)

        return withTimeoutOrNull(15_000L) { deferred.await() } ?: false
    }

    private fun ensureReceiverRegistered() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(ACTION_USB_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(
            context,
            usbReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
    }

    private fun findBulkOutEndpoint(device: UsbDevice): Pair<UsbInterface?, UsbEndpoint?> {
        for (i in 0 until device.interfaceCount) {
            val iface = device.getInterface(i)
            for (e in 0 until iface.endpointCount) {
                val ep = iface.getEndpoint(e)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK &&
                    ep.direction == UsbConstants.USB_DIR_OUT
                ) {
                    return iface to ep
                }
            }
        }
        return null to null
    }

    private fun configureUartLine(conn: UsbDeviceConnection, device: UsbDevice, iface: UsbInterface) {
        when (device.vendorId) {
            VID_QINHENG_CH340 -> {
                conn.controlTransfer(0x40, 0xA1, 0, 0, null, 0, 500)
                val (factor, divisor) = ch340BaudParams(baudRate)
                conn.controlTransfer(0x40, 0x9A, 0x1312, factor, null, 0, 500)
                conn.controlTransfer(0x40, 0x9A, 0x0F2C, divisor, null, 0, 500)
                conn.controlTransfer(0x40, 0xA4, 0xDF, 0, null, 0, 500)
            }

            VID_SILABS_CP210X -> {
                conn.controlTransfer(0x41, 0x00, 0x0001, iface.id, null, 0, 500)
                val baudLe = byteArrayOf(
                    (baudRate and 0xFF).toByte(),
                    ((baudRate shr 8) and 0xFF).toByte(),
                    ((baudRate shr 16) and 0xFF).toByte(),
                    ((baudRate shr 24) and 0xFF).toByte()
                )
                conn.controlTransfer(0x41, 0x1E, 0, iface.id, baudLe, 4, 500)
            }

            VID_FTDI -> {
                conn.controlTransfer(0x40, 0x00, 0x0000, 0, null, 0, 500)
                val ftdiDiv = (3_000_000 / baudRate.coerceAtLeast(300)).coerceIn(1, 0xFFFF)
                conn.controlTransfer(0x40, 0x03, ftdiDiv, 0, null, 0, 500)
                conn.controlTransfer(0x40, 0x04, 0x0008, 0, null, 0, 500)
            }

            else -> {
                conn.controlTransfer(0x21, 0x22, 0x0003, 0, null, 0, 500)
                val lineCoding = byteArrayOf(
                    (baudRate and 0xFF).toByte(),
                    ((baudRate shr 8) and 0xFF).toByte(),
                    ((baudRate shr 16) and 0xFF).toByte(),
                    ((baudRate shr 24) and 0xFF).toByte(),
                    0x00,
                    0x00,
                    0x08
                )
                conn.controlTransfer(0x21, 0x20, 0, 0, lineCoding, lineCoding.size, 500)
            }
        }
    }

    private fun ch340BaudParams(baud: Int): Pair<Int, Int> = when (baud) {
        115200 -> 0xCC03 to 0x0008
        57600 -> 0x9803 to 0x0010
        38400 -> 0x6403 to 0x0018
        19200 -> 0xD902 to 0x000C
        else -> 0xB202 to 0x0018
    }

    override suspend fun sendReport(report8Bytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val conn = connection ?: return@withContext false
        val ep = bulkOutEndpoint ?: return@withContext false
        val frame = when (protocol) {
            SerialBridgeProtocol.CH9329 -> buildCh9329KeyboardFrame(report8Bytes)
            SerialBridgeProtocol.KEYOPS_CDC -> buildKeyOpsCdcLine(report8Bytes)
        }
        val written = conn.bulkTransfer(ep, frame, frame.size, 1000)
        if (written < 0) {
            onLog("USB-OTG", "Error bulkTransfer ($written)", LogSeverity.ERROR)
            _state.value = _state.value.copy(status = ConnectionStatus.ERROR, lastError = "Fallo escritura USB")
            false
        } else {
            true
        }
    }

    override suspend fun sendMouseReport(report4Bytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val conn = connection ?: return@withContext false
        val ep = bulkOutEndpoint ?: return@withContext false
        val frame = when (protocol) {
            SerialBridgeProtocol.CH9329 -> buildCh9329MouseFrame(report4Bytes)
            SerialBridgeProtocol.KEYOPS_CDC -> buildKeyOpsCdcMouseLine(report4Bytes)
        }
        conn.bulkTransfer(ep, frame, frame.size, 500) >= 0
    }

    override fun disconnect() {
        runCatching {
            claimedInterface?.let { connection?.releaseInterface(it) }
            connection?.close()
        }
        connection = null
        claimedInterface = null
        bulkOutEndpoint = null
        activeDeviceId = null
        _state.value = TransportSnapshot(
            type = TransportType.USB_SERIAL_BRIDGE,
            status = ConnectionStatus.DISCONNECTED,
            endpointLabel = "Puente USB-OTG desconectado"
        )
    }

    fun releaseReceiver() {
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(usbReceiver) }
            receiverRegistered = false
        }
    }
}
