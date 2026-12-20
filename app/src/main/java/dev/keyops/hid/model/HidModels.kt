package dev.keyops.hid.model

import kotlinx.serialization.Serializable

@Serializable
enum class TransportType(val code: String, val label: String) {
    BLUETOOTH_HID("BT-HID", "Bluetooth HID (Nativo)"),
    USB_GADGET("USB-GADGET", "USB Gadget (/dev/hidg0)"),
    USB_SERIAL_BRIDGE("USB-OTG", "USB-OTG Bridge (CH9329/CDC)"),
    SIMULATOR("SIM", "Simulador Local (Dry-Run)")
}

@Serializable
enum class KeyboardLayout(val code: String, val displayName: String) {
    EN_US("EN-US", "English (US QWERTY)"),
    ES_LATAM("ES-LA", "Español (Latinoamérica)"),
    ES_ES("ES-ES", "Español (España)")
}

@Serializable
enum class TerminalThemeMode(val code: String, val label: String) {
    MATRIX_GREEN("MATRIX", "Verde Matrix"),
    CYBER_CYAN("CYBER", "Cian Cyber"),
    AMBER_RETRO("AMBER", "Ámbar Retro")
}

@Serializable
enum class SpeedProfile(
    val code: String,
    val label: String,
    val keyHoldMs: Long,
    val interKeyMs: Long,
    val lineDelayMs: Long
) {
    TURBO("TURBO", "Turbo (2ms)", 2L, 3L, 80L),
    FAST("FAST", "Rápido (8ms)", 6L, 8L, 120L),
    SAFE_BIOS("SAFE", "Seguro BIOS/BT (18ms)", 12L, 18L, 200L),
    ULTRA_SAFE("SLOW", "Lento/Legacy (35ms)", 20L, 35L, 350L)
}

@Serializable
enum class SerialBridgeProtocol(val code: String, val label: String) {
    CH9329("CH9329", "CH9329 Hardware UART-HID"),
    KEYOPS_CDC("KEYOPS-CDC", "RP2040 / ESP32-S3 KeyOps Bridge")
}

enum class ConnectionStatus {
    DISCONNECTED,
    INITIALIZING,
    ADVERTISING,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class LedState(
    val numLock: Boolean = false,
    val capsLock: Boolean = false,
    val scrollLock: Boolean = false
)

data class BondedHost(
    val name: String,
    val address: String,
    val isConnected: Boolean = false
)

data class UsbSerialDeviceInfo(
    val deviceId: Int,
    val productName: String,
    val vendorId: Int,
    val productId: Int,
    val chipHint: String,
    val hasPermission: Boolean
)

data class UsbGadgetDiagnostics(
    val hasSu: Boolean = false,
    val hidg0Exists: Boolean = false,
    val hidg0Writable: Boolean = false,
    val configFsExists: Boolean = false,
    val udcName: String = "",
    val detail: String = ""
)

data class InjectionProgress(
    val isInjecting: Boolean = false,
    val scriptName: String = "",
    val currentStep: Int = 0,
    val totalSteps: Int = 0,
    val currentPreview: String = ""
) {
    val fraction: Float
        get() = if (totalSteps <= 0) 0f else (currentStep.toFloat() / totalSteps).coerceIn(0f, 1f)
}

enum class LogSeverity {
    INFO,
    TX,
    SUCCESS,
    WARN,
    ERROR
}

data class TerminalLogEntry(
    val id: Long,
    val timestamp: String,
    val source: String,
    val message: String,
    val severity: LogSeverity = LogSeverity.INFO,
    val hexFrame: String? = null
)

data class HidKeyStroke(
    val modifierMask: Int,
    val keyCode: Int
)
