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
 * Direct USB Cable Keyboard Gadget (/dev/hidg0) for rooted Android devices
 * with kernel CONFIG_USB_CONFIGFS_F_HID (e.g. Kali NetHunter, custom kernels, Magisk HID modules).
 *
 * Works inside BIOS/UEFI, Windows Recovery (WinRE), GRUB, and OOBE without drivers.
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
    private var suProcess: Process? = null

    @Volatile
    private var suStdin: OutputStream? = null

    suspend fun probeDiagnostics(): UsbGadgetDiagnostics = withContext(Dispatchers.IO) {
        val hidgFile = File("/dev/hidg0")
        val hidgExists = hidgFile.exists()
        val hidgWritable = hidgFile.canWrite()
        val configFsExists = File("/config/usb_gadget").exists()
        val udc = runCommandQuick(arrayOf("getprop", "sys.usb.controller")).trim()
        val suResult = runSuCommand("id", timeoutMs = 2500L)
        val hasSu = suResult.first == 0 && suResult.second.contains("uid=0")

        val detail = buildString {
            append(if (hasSu) "ROOT: OK" else "ROOT: NO DETECTADO")
            append(" | /dev/hidg0: ")
            append(
                when {
                    hidgWritable -> "LISTO (RW)"
                    hidgExists -> "EXISTE (requiere chmod/su)"
                    else -> "AUSENTE"
                }
            )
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
     * Attempts to mount an 8-byte Boot Keyboard HID gadget via Linux USB ConfigFS using root.
     */
    suspend fun setupConfigFsGadget(): Boolean = withContext(Dispatchers.IO) {
        onLog("USB-HID", "Configurando USB ConfigFS Boot Keyboard via su...", LogSeverity.INFO)
        val descHexEscaped = HidDescriptors.USB_BOOT_KEYBOARD_DESCRIPTOR
            .joinToString("") { "\\x%02x".format(it) }

        val script = """
            set -e
            G=/config/usb_gadget/g1
            if [ ! -d "${'$'}G" ]; then
                G=$(ls -d /config/usb_gadget/* 2>/dev/null | head -n 1)
            fi
            if [ -z "${'$'}G" ] || [ ! -d "${'$'}G" ]; then
                echo "NO_CONFIGFS_GADGET"
                exit 2
            fi
            mkdir -p "${'$'}G/functions/hid.usb0"
            echo 1 > "${'$'}G/functions/hid.usb0/protocol"
            echo 1 > "${'$'}G/functions/hid.usb0/subclass"
            echo 8 > "${'$'}G/functions/hid.usb0/report_length"
            printf '$descHexEscaped' > "${'$'}G/functions/hid.usb0/report_desc"
            CFG=$(ls -d "${'$'}G/configs/"* 2>/dev/null | head -n 1)
            if [ -z "${'$'}CFG" ]; then
                mkdir -p "${'$'}G/configs/b.1"
                CFG="${'$'}G/configs/b.1"
            fi
            ln -sf "${'$'}G/functions/hid.usb0" "${'$'}CFG/hid.usb0"
            UDC=$(getprop sys.usb.controller)
            if [ -n "${'$'}UDC" ]; then
                echo "" > "${'$'}G/UDC" 2>/dev/null || true
                echo "${'$'}UDC" > "${'$'}G/UDC"
            fi
            chmod 666 /dev/hidg0 2>/dev/null || true
            ls -l /dev/hidg0
        """.trimIndent()

        val (code, output) = runSuCommand(script, timeoutMs = 6000L)
        if (code == 0 && File("/dev/hidg0").exists()) {
            onLog("USB-HID", "ConfigFS HID montado: $output", LogSeverity.SUCCESS)
            probeDiagnostics()
            true
        } else {
            onLog(
                "USB-HID",
                "Fallo al montar ConfigFS HID (code=$code): ${output.ifBlank { "Kernel sin CONFIG_USB_CONFIGFS_F_HID o sin root" }}",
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
                    "Requiere teléfono con root + kernel HID (usa Bluetooth HID o USB-OTG Bridge)"
                } else {
                    "No existe /dev/hidg0 ni ConfigFS HID en este kernel"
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
            runSuCommand("chmod 666 /dev/hidg0", timeoutMs = 2500L)
        }

        if (hidgFile.canWrite()) {
            try {
                directStream = FileOutputStream(hidgFile)
                _state.value = TransportSnapshot(
                    type = TransportType.USB_GADGET,
                    status = ConnectionStatus.CONNECTED,
                    endpointLabel = "/dev/hidg0 (Direct IO)"
                )
                onLog("USB-HID", "Canal directo abierto en /dev/hidg0", LogSeverity.SUCCESS)
                return@withContext true
            } catch (e: Exception) {
                onLog("USB-HID", "Fallo IO directo, intentando pipe su: ${e.message}", LogSeverity.WARN)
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

    override fun disconnect() {
        try {
            directStream?.close()
        } catch (_: Exception) {
        }
        directStream = null

        try {
            suStdin?.close()
        } catch (_: Exception) {
        }
        suStdin = null

        try {
            suProcess?.destroy()
        } catch (_: Exception) {
        }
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
