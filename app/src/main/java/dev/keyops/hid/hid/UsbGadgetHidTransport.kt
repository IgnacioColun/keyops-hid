package dev.keyops.hid.hid

import dev.keyops.hid.model.ConnectionStatus
import dev.keyops.hid.model.LogSeverity
import dev.keyops.hid.model.TransportType
import dev.keyops.hid.model.UsbGadgetDiagnostics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit

/**
 * Direct USB Cable Keyboard + Mouse Gadget (/dev/hidg0 + optional /dev/hidg1)
 * for rooted Android devices with kernel CONFIG_USB_CONFIGFS_F_HID.
 *
 * Works inside BIOS/UEFI, Windows Setup, WinRE, GRUB, and OOBE over standard USB cable.
 */
class UsbGadgetHidTransport(
    private val onLog: (source: String, msg: String, severity: LogSeverity) -> Unit
) : HidTransport {

    override val type: TransportType = TransportType.USB_GADGET

    private val _state = MutableStateFlow(
        TransportSnapshot(
            type = TransportType.USB_GADGET,
            status = ConnectionStatus.DISCONNECTED,
            endpointLabel = "/dev/hidg0 sin enlazar"
        )
    )
    override val state: StateFlow<TransportSnapshot> = _state.asStateFlow()

    private val _diagnostics = MutableStateFlow(UsbGadgetDiagnostics())
    val diagnostics: StateFlow<UsbGadgetDiagnostics> = _diagnostics.asStateFlow()

    @Volatile
    private var directStream: FileOutputStream? = null

    @Volatile
    private var mouseStream: FileOutputStream? = null

    @Volatile
    private var suProcess: Process? = null

    @Volatile
    private var suStdin: OutputStream? = null

    fun isHidg0Present(): Boolean = File("/dev/hidg0").exists()

    suspend fun probeDiagnostics(): UsbGadgetDiagnostics = withContext(Dispatchers.IO) {
        val hidgFile = File("/dev/hidg0")
        val hidg1File = File("/dev/hidg1")
        val hidgExists = hidgFile.exists()
        val hidgWritable = hidgFile.canWrite()
        val configFsExists = File("/config/usb_gadget").exists() ||
            File("/sys/kernel/config/usb_gadget").exists()
        val udc = runCommandQuick(arrayOf("getprop", "sys.usb.controller")).trim()
        val suResult = runSuCommand("id", timeoutMs = 2500L)
        val hasSu = suResult.first == 0 && suResult.second.contains("uid=0")

        val detail = buildString {
            append(if (hasSu) "ROOT: OK" else "ROOT: NO")
            append(" | /dev/hidg0: ")
            append(
                when {
                    hidgWritable -> "LISTO"
                    hidgExists -> "EXISTE (chmod)"
                    else -> "AUSENTE"
                }
            )
            if (hidg1File.exists()) append(" | Mouse(/dev/hidg1): SI")
            append(" | ConfigFS: ")
            append(if (configFsExists) "SI" else "NO")
            if (udc.isNotBlank()) append(" | UDC: $udc")
        }

        val diag = UsbGadgetDiagnostics(
            hasSu = hasSu,
            hidg0Exists = hidgExists,
            hidg0Writable = hidgWritable,
            configFsExists = configFsExists,
            udcName = udc,
            detail = detail
        )
        _diagnostics.value = diag
        diag
    }

    /**
     * Attempts to mount an 8-byte Boot Keyboard (/dev/hidg0) and optional 4-byte Mouse (/dev/hidg1)
     * via Linux USB ConfigFS using root. Supports both /config/usb_gadget and /sys/kernel/config/usb_gadget.
     */
    suspend fun setupConfigFsGadget(): Boolean = withContext(Dispatchers.IO) {
        onLog("USB-HID", "Configurando USB ConfigFS Boot Keyboard+Mouse via su...", LogSeverity.INFO)
        val kbDescHex = HidDescriptors.USB_BOOT_KEYBOARD_DESCRIPTOR
            .joinToString("") { "\\x%02x".format(it) }
        val msDescHex = HidDescriptors.USB_MOUSE_DESCRIPTOR
            .joinToString("") { "\\x%02x".format(it) }

        val script = """
            set -e
            BASE=""
            if [ -d /config/usb_gadget ]; then
                BASE=/config/usb_gadget
            elif [ -d /sys/kernel/config/usb_gadget ]; then
                BASE=/sys/kernel/config/usb_gadget
            else
                mkdir -p /config 2>/dev/null || true
                mount -t configfs none /config 2>/dev/null || true
                if [ -d /config/usb_gadget ]; then BASE=/config/usb_gadget; fi
            fi
            if [ -z "${'$'}BASE" ]; then
                echo "NO_CONFIGFS_PATH"
                exit 2
            fi
            G=${'$'}BASE/g1
            if [ ! -d "${'$'}G" ]; then
                G=$(ls -d "${'$'}BASE/"* 2>/dev/null | head -n 1)
            fi
            if [ -z "${'$'}G" ] || [ ! -d "${'$'}G" ]; then
                G=${'$'}BASE/g1
                mkdir -p "${'$'}G/strings/0x409" "${'$'}G/configs/b.1/strings/0x409"
                echo 0x1d6b > "${'$'}G/idVendor"
                echo 0x0104 > "${'$'}G/idProduct"
                echo "GhostKey" > "${'$'}G/strings/0x409/manufacturer"
                echo "GhostKey USB HID" > "${'$'}G/strings/0x409/product"
                echo "GK0001" > "${'$'}G/strings/0x409/serialnumber"
            fi
            mkdir -p "${'$'}G/functions/hid.usb0"
            echo 1 > "${'$'}G/functions/hid.usb0/protocol"
            echo 1 > "${'$'}G/functions/hid.usb0/subclass"
            echo 8 > "${'$'}G/functions/hid.usb0/report_length"
            printf '$kbDescHex' > "${'$'}G/functions/hid.usb0/report_desc"

            CFG=$(ls -d "${'$'}G/configs/"* 2>/dev/null | head -n 1)
            if [ -z "${'$'}CFG" ]; then
                mkdir -p "${'$'}G/configs/b.1"
                CFG="${'$'}G/configs/b.1"
            fi
            ln -sf "${'$'}G/functions/hid.usb0" "${'$'}CFG/hid.usb0"

            # Optional secondary HID mouse endpoint (non-fatal if kernel limits HID count)
            if mkdir -p "${'$'}G/functions/hid.usb1" 2>/dev/null; then
                echo 2 > "${'$'}G/functions/hid.usb1/protocol" 2>/dev/null || true
                echo 1 > "${'$'}G/functions/hid.usb1/subclass" 2>/dev/null || true
                echo 4 > "${'$'}G/functions/hid.usb1/report_length" 2>/dev/null || true
                printf '$msDescHex' > "${'$'}G/functions/hid.usb1/report_desc" 2>/dev/null || true
                ln -sf "${'$'}G/functions/hid.usb1" "${'$'}CFG/hid.usb1" 2>/dev/null || true
            fi

            UDC=$(getprop sys.usb.controller)
            if [ -z "${'$'}UDC" ]; then
                UDC=$(ls /sys/class/udc 2>/dev/null | head -n 1)
            fi
            if [ -n "${'$'}UDC" ]; then
                echo "" > "${'$'}G/UDC" 2>/dev/null || true
                echo "${'$'}UDC" > "${'$'}G/UDC"
            fi
            chmod 666 /dev/hidg* 2>/dev/null || true
            ls -l /dev/hidg*
        """.trimIndent()

        val (code, output) = runSuCommand(script, timeoutMs = 6000L)
        if (code == 0 && File("/dev/hidg0").exists()) {
            onLog("USB-HID", "ConfigFS HID montado: $output", LogSeverity.SUCCESS)
            probeDiagnostics()
            true
        } else {
            onLog(
                "USB-HID",
                "Fallo ConfigFS HID (code=$code): ${output.ifBlank { "Kernel sin CONFIG_USB_CONFIGFS_F_HID o sin root" }}",
                LogSeverity.ERROR
            )
            probeDiagnostics()
            false
        }
    }

    override suspend fun initialize(): Boolean = withContext(Dispatchers.IO) {
        disconnect()
        _state.value = _state.value.copy(
            status = ConnectionStatus.INITIALIZING,
            endpointLabel = "Abriendo /dev/hidg0..."
        )

        val diag = probeDiagnostics()
        val hidgFile = File("/dev/hidg0")
        val hidg1File = File("/dev/hidg1")

        if (!hidgFile.exists()) {
            if (diag.hasSu && diag.configFsExists) {
                val mounted = setupConfigFsGadget()
                if (!mounted) {
                    _state.value = TransportSnapshot(
                        type = TransportType.USB_GADGET,
                        status = ConnectionStatus.ERROR,
                        endpointLabel = "/dev/hidg0 no disponible",
                        lastError = "Kernel sin soporte HID Gadget o ConfigFS bloqueado"
                    )
                    return@withContext false
                }
            } else {
                val reason = if (!diag.hasSu) {
                    "USB directo requiere root+kernel HID. Sin root usa puente USB-OTG (CH9329/RP2040) o Bluetooth."
                } else {
                    "No existe /dev/hidg0 ni ConfigFS HID en este kernel."
                }
                _state.value = TransportSnapshot(
                    type = TransportType.USB_GADGET,
                    status = ConnectionStatus.ERROR,
                    endpointLabel = "/dev/hidg0 ausente",
                    lastError = reason
                )
                onLog("USB-HID", reason, LogSeverity.ERROR)
                return@withContext false
            }
        }

        if (!hidgFile.canWrite() && diag.hasSu) {
            runSuCommand("chmod 666 /dev/hidg*", timeoutMs = 2500L)
        }

        if (hidg1File.exists() && hidg1File.canWrite()) {
            runCatching { mouseStream = FileOutputStream(hidg1File) }
        }

        if (hidgFile.canWrite()) {
            try {
                directStream = FileOutputStream(hidgFile)
                val mouseTag = if (mouseStream != null) " + Mouse" else ""
                _state.value = TransportSnapshot(
                    type = TransportType.USB_GADGET,
                    status = ConnectionStatus.CONNECTED,
                    endpointLabel = "/dev/hidg0$mouseTag"
                )
                onLog("USB-HID", "USB Gadget activo (/dev/hidg0$mouseTag)", LogSeverity.SUCCESS)
                return@withContext true
            } catch (e: Exception) {
                onLog("USB-HID", "Fallo IO directo, intentando root pipe: ${e.message}", LogSeverity.WARN)
            }
        }

        if (diag.hasSu) {
            try {
                val proc = ProcessBuilder("su", "-c", "cat > /dev/hidg0")
                    .redirectErrorStream(true)
                    .start()
                suProcess = proc
                suStdin = proc.outputStream
                _state.value = TransportSnapshot(
                    type = TransportType.USB_GADGET,
                    status = ConnectionStatus.CONNECTED,
                    endpointLabel = "/dev/hidg0 (Root Pipe)"
                )
                onLog("USB-HID", "Canal root pipe abierto en /dev/hidg0", LogSeverity.SUCCESS)
                return@withContext true
            } catch (e: Exception) {
                _state.value = TransportSnapshot(
                    type = TransportType.USB_GADGET,
                    status = ConnectionStatus.ERROR,
                    endpointLabel = "Error root pipe",
                    lastError = e.message
                )
                onLog("USB-HID", "Error abriendo root pipe: ${e.message}", LogSeverity.ERROR)
                return@withContext false
            }
        }

        _state.value = TransportSnapshot(
            type = TransportType.USB_GADGET,
            status = ConnectionStatus.ERROR,
            endpointLabel = "Permiso denegado /dev/hidg0",
            lastError = "No hay permisos de escritura ni su disponible"
        )
        false
    }

    override suspend fun sendReport(report8Bytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        try {
            val direct = directStream
            if (direct != null) {
                direct.write(report8Bytes)
                direct.flush()
                return@withContext true
            }
            val pipe = suStdin
            if (pipe != null) {
                pipe.write(report8Bytes)
                pipe.flush()
                return@withContext true
            }
            false
        } catch (e: Exception) {
            onLog("USB-HID", "Error escribiendo en /dev/hidg0: ${e.message}", LogSeverity.ERROR)
            _state.value = _state.value.copy(
                status = ConnectionStatus.ERROR,
                lastError = "Cable desconectado o error E/S: ${e.message}"
            )
            false
        }
    }

    override suspend fun sendMouseReport(report4Bytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val ms = mouseStream ?: return@withContext false
        try {
            ms.write(report4Bytes)
            ms.flush()
            true
        } catch (_: Exception) {
            false
        }
    }

    override fun disconnect() {
        runCatching { directStream?.close() }
        directStream = null

        runCatching { mouseStream?.close() }
        mouseStream = null

        runCatching { suStdin?.close() }
        suStdin = null

        runCatching { suProcess?.destroy() }
        suProcess = null

        _state.value = TransportSnapshot(
            type = TransportType.USB_GADGET,
            status = ConnectionStatus.DISCONNECTED,
            endpointLabel = "/dev/hidg0 cerrado"
        )
    }

    private fun runCommandQuick(cmd: Array<String>): String {
        return try {
            val proc = ProcessBuilder(*cmd).redirectErrorStream(true).start()
            proc.waitFor(1500L, TimeUnit.MILLISECONDS)
            proc.inputStream.bufferedReader().readText()
        } catch (_: Exception) {
            ""
        }
    }

    private fun runSuCommand(script: String, timeoutMs: Long): Pair<Int, String> {
        return try {
            val proc = ProcessBuilder("su", "-c", script).redirectErrorStream(true).start()
            val finished = proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                proc.destroyForcibly()
                return -1 to "Timeout su"
            }
            val output = proc.inputStream.bufferedReader().readText().trim()
            proc.exitValue() to output
        } catch (e: Exception) {
            -1 to (e.message ?: "su error")
        }
    }
}
