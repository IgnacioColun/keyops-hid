package dev.keyops.hid.hid

import android.content.Context
import dev.keyops.hid.model.BondedHost
import dev.keyops.hid.model.ConnectionStatus
import dev.keyops.hid.model.HidKeyStroke
import dev.keyops.hid.model.InjectionProgress
import dev.keyops.hid.model.KeyboardLayout
import dev.keyops.hid.model.LogSeverity
import dev.keyops.hid.model.ScriptEntry
import dev.keyops.hid.model.SerialBridgeProtocol
import dev.keyops.hid.model.SpeedProfile
import dev.keyops.hid.model.TerminalLogEntry
import dev.keyops.hid.model.TransportType
import dev.keyops.hid.model.UsbGadgetDiagnostics
import dev.keyops.hid.model.UsbSerialDeviceInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * Central orchestrator managing active HID transport, live keystroke transmission,
 * script compilation/execution, hex packet telemetry, and emergency abort.
 */
class HidCoordinator(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val logSeq = AtomicLong(1L)
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    private val _logs = MutableStateFlow<List<TerminalLogEntry>>(emptyList())
    val logs: StateFlow<List<TerminalLogEntry>> = _logs.asStateFlow()

    val simulatorTransport = SimulatorHidTransport()
    val bluetoothTransport = BluetoothHidTransport(appContext, ::appendLog)
    val usbGadgetTransport = UsbGadgetHidTransport(::appendLog)
    val usbSerialTransport = UsbSerialBridgeTransport(appContext, ::appendLog)

    private val _activeTransportType = MutableStateFlow(TransportType.BLUETOOTH_HID)
    val activeTransportType: StateFlow<TransportType> = _activeTransportType.asStateFlow()

    private val _transportSnapshot = MutableStateFlow(
        TransportSnapshot(TransportType.BLUETOOTH_HID, ConnectionStatus.DISCONNECTED, "Sin inicializar")
    )
    val transportSnapshot: StateFlow<TransportSnapshot> = _transportSnapshot.asStateFlow()

    private val _keyboardLayout = MutableStateFlow(KeyboardLayout.ES_LATAM)
    val keyboardLayout: StateFlow<KeyboardLayout> = _keyboardLayout.asStateFlow()

    private val _speedProfile = MutableStateFlow(SpeedProfile.FAST)
    val speedProfile: StateFlow<SpeedProfile> = _speedProfile.asStateFlow()

    private val _progress = MutableStateFlow(InjectionProgress())
    val progress: StateFlow<InjectionProgress> = _progress.asStateFlow()

    private val _hexTraceEnabled = MutableStateFlow(true)
    val hexTraceEnabled: StateFlow<Boolean> = _hexTraceEnabled.asStateFlow()

    private val _liveEchoBuffer = MutableStateFlow("")
    val liveEchoBuffer: StateFlow<String> = _liveEchoBuffer.asStateFlow()

    val bondedHosts: StateFlow<List<BondedHost>> = bluetoothTransport.bondedHosts
    val usbSerialDevices: StateFlow<List<UsbSerialDeviceInfo>> = usbSerialTransport.devices
    val usbGadgetDiagnostics: StateFlow<UsbGadgetDiagnostics> = usbGadgetTransport.diagnostics

    private var transportObserverJob: Job? = null
    private var injectionJob: Job? = null

    init {
        appendLog("KERNEL", "KeyOps HID Engine inicializado (Boot Keyboard 8B)", LogSeverity.INFO)
        observeActiveTransport(TransportType.BLUETOOTH_HID)
    }

    private fun transportFor(type: TransportType): HidTransport = when (type) {
        TransportType.BLUETOOTH_HID -> bluetoothTransport
        TransportType.USB_GADGET -> usbGadgetTransport
        TransportType.USB_SERIAL_BRIDGE -> usbSerialTransport
        TransportType.SIMULATOR -> simulatorTransport
    }

    private fun observeActiveTransport(type: TransportType) {
        transportObserverJob?.cancel()
        val transport = transportFor(type)
        _transportSnapshot.value = transport.state.value
        transportObserverJob = scope.launch {
            transport.state.collectLatest { snapshot ->
                _transportSnapshot.value = snapshot
                if (snapshot.status == ConnectionStatus.CONNECTED &&
                    type == TransportType.BLUETOOTH_HID
                ) {
                    HidForegroundService.startOrUpdate(appContext, "BT HID: ${snapshot.endpointLabel}")
                } else if (snapshot.status == ConnectionStatus.DISCONNECTED) {
                    HidForegroundService.stop(appContext)
                }
            }
        }
    }

    fun selectTransport(type: TransportType) {
        if (_activeTransportType.value == type) return
        abortInjection()
        transportFor(_activeTransportType.value).disconnect()
        _activeTransportType.value = type
        observeActiveTransport(type)
        appendLog("MUX", "Transporte seleccionado: ${type.label}", LogSeverity.INFO)
    }

    fun setKeyboardLayout(layout: KeyboardLayout) {
        _keyboardLayout.value = layout
        appendLog("KEYMAP", "Distribución objetivo: ${layout.displayName}", LogSeverity.INFO)
    }

    fun setSpeedProfile(profile: SpeedProfile) {
        _speedProfile.value = profile
        appendLog("TIMING", "Perfil de velocidad: ${profile.label}", LogSeverity.INFO)
    }

    fun setHexTraceEnabled(enabled: Boolean) {
        _hexTraceEnabled.value = enabled
    }

    fun setSerialProtocol(protocol: SerialBridgeProtocol, baudRate: Int) {
        usbSerialTransport.protocol = protocol
        usbSerialTransport.baudRate = baudRate
        appendLog("USB-OTG", "Protocolo puente: ${protocol.code} @ $baudRate", LogSeverity.INFO)
    }

    fun initializeActiveTransport() {
        scope.launch {
            val transport = transportFor(_activeTransportType.value)
            val ok = transport.initialize()
            if (!ok) {
                appendLog(
                    _activeTransportType.value.code,
                    transport.state.value.lastError ?: "No se pudo inicializar el transporte",
                    LogSeverity.WARN
                )
            }
        }
    }

    fun connectBluetoothHost(address: String) {
        scope.launch {
            selectTransport(TransportType.BLUETOOTH_HID)
            bluetoothTransport.connectToHost(address)
        }
    }

    fun disconnectActiveTransport() {
        abortInjection()
        transportFor(_activeTransportType.value).disconnect()
        HidForegroundService.stop(appContext)
    }

    fun refreshHardwareProbes() {
        bluetoothTransport.refreshBondedHosts()
        usbSerialTransport.scanDevices()
        scope.launch {
            usbGadgetTransport.probeDiagnostics()
        }
    }

    fun setupUsbGadgetConfigFs() {
        scope.launch {
            selectTransport(TransportType.USB_GADGET)
            if (usbGadgetTransport.setupConfigFsGadget()) {
                usbGadgetTransport.initialize()
            }
        }
    }

    fun connectUsbSerialDevice(deviceId: Int) {
        scope.launch {
            selectTransport(TransportType.USB_SERIAL_BRIDGE)
            usbSerialTransport.connectDevice(deviceId)
        }
    }

    fun injectScript(script: ScriptEntry, dryRunOverride: Boolean = false) {
        val targetTransport = if (dryRunOverride) simulatorTransport else transportFor(_activeTransportType.value)
        val layout = _keyboardLayout.value
        val speed = _speedProfile.value

        if (!dryRunOverride && targetTransport.state.value.status != ConnectionStatus.CONNECTED) {
            appendLog(
                "TX",
                "Transporte ${targetTransport.type.code} no conectado. Usa LINK/HID o [DRY-RUN].",
                LogSeverity.ERROR
            )
            return
        }

        val actions = ScriptParser.compile(script, layout, speed.lineDelayMs)
        if (actions.isEmpty()) {
            appendLog("PARSER", "Script '${script.name}' vacío o sin teclas válidas", LogSeverity.WARN)
            return
        }

        val totalUnits = actions.sumOf {
            when (it) {
                is HidAction.TypeText -> it.strokes.size.coerceAtLeast(1)
                is HidAction.KeyCombo -> 1
                is HidAction.Delay -> 1
            }
        }

        injectionJob?.cancel()
        injectionJob = scope.launch {
            val modeTag = if (dryRunOverride) "SIM" else targetTransport.type.code
            appendLog(
                modeTag,
                "Inyectando '${script.name}' [${layout.code} | ${speed.code}] ($totalUnits ops)...",
                LogSeverity.INFO
            )

            var completed = 0
            _progress.value = InjectionProgress(
                isInjecting = true,
                scriptName = script.name,
                currentStep = 0,
                totalSteps = totalUnits,
                currentPreview = script.name
            )

            try {
                for (action in actions) {
                    when (action) {
                        is HidAction.Delay -> {
                            _progress.value = _progress.value.copy(
                                currentStep = ++completed,
                                currentPreview = "DELAY ${action.durationMs}ms"
                            )
                            delay(action.durationMs)
                        }

                        is HidAction.KeyCombo -> {
                            _progress.value = _progress.value.copy(
                                currentStep = ++completed,
                                currentPreview = action.label
                            )
                            val ok = sendSingleStroke(targetTransport, action.stroke, speed, action.label)
                            if (!ok) {
                                appendLog(modeTag, "Fallo enviando combo ${action.label}", LogSeverity.ERROR)
                                break
                            }
                        }

                        is HidAction.TypeText -> {
                            val preview = action.text.take(48)
                            for (stroke in action.strokes) {
                                val ok = sendSingleStroke(targetTransport, stroke, speed, null)
                                completed++
                                _progress.value = _progress.value.copy(
                                    currentStep = completed,
                                    currentPreview = preview
                                )
                                if (!ok) {
                                    appendLog(modeTag, "Inyección interrumpida por error de transporte", LogSeverity.ERROR)
                                    throw CancellationException("Transport write error")
                                }
                            }
                            if (action.strokes.isEmpty()) {
                                completed++
                            }
                            appendLog(modeTag, "TX >> ${action.text}", LogSeverity.TX)
                        }
                    }
                }
                appendLog(modeTag, "Inyección completada: ${script.name}", LogSeverity.SUCCESS)
            } catch (_: CancellationException) {
                try {
                    targetTransport.releaseAll()
                } catch (_: Exception) {
                }
                appendLog(modeTag, "Inyección detenida (teclas liberadas)", LogSeverity.WARN)
            } finally {
                _progress.value = InjectionProgress()
            }
        }
    }

    fun sendQuickLine(line: String, appendEnter: Boolean = true) {
        if (line.isEmpty()) return
        val transport = transportFor(_activeTransportType.value)
        if (transport.state.value.status != ConnectionStatus.CONNECTED) {
            appendLog("TTY", "Sin host conectado: cambia a SIM o enlaza BT/USB", LogSeverity.WARN)
            return
        }
        val layout = _keyboardLayout.value
        val speed = _speedProfile.value
        val strokes = KeyboardLayoutEngine.encodeText(line, layout).toMutableList()
        if (appendEnter) {
            strokes += HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_ENTER)
        }

        scope.launch {
            for (s in strokes) {
                if (!sendSingleStroke(transport, s, speed, null)) return@launch
            }
            appendLog(transport.type.code, "TTY >> $line${if (appendEnter) " [↵]" else ""}", LogSeverity.TX)
        }
    }

    fun sendQuickCombo(label: String, modifierMask: Int, keyCode: Int) {
        val transport = connectedTransportOrWarn() ?: return
        val speed = _speedProfile.value
        scope.launch {
            val ok = sendSingleStroke(transport, HidKeyStroke(modifierMask, keyCode), speed, label)
            if (ok && !_hexTraceEnabled.value) {
                appendLog(transport.type.code, "KEY >> [$label]", LogSeverity.TX)
            }
        }
    }

    fun sendVirtualKey(label: String, keyCode: Int, activeModifiers: Int) {
        val transport = connectedTransportOrWarn() ?: return
        val speed = _speedProfile.value

        if (activeModifiers == HidKeyCodes.MOD_NONE) {
            when (keyCode) {
                HidKeyCodes.KEY_ENTER -> {
                    val flushed = _liveEchoBuffer.value
                    _liveEchoBuffer.value = ""
                    if (flushed.isNotEmpty()) {
                        appendLog(transport.type.code, "$ $flushed", LogSeverity.TX)
                    } else {
                        appendLog(transport.type.code, "KEY >> [ENTER]", LogSeverity.TX)
                    }
                }
                HidKeyCodes.KEY_BACKSPACE -> {
                    val cur = _liveEchoBuffer.value
                    if (cur.isNotEmpty()) _liveEchoBuffer.value = cur.dropLast(1)
                }
                HidKeyCodes.KEY_SPACE -> {
                    _liveEchoBuffer.value += " "
                }
                else -> {
                    appendLog(transport.type.code, "KEY >> [$label]", LogSeverity.TX)
                }
            }
        } else {
            val prefix = formatModifierPrefix(activeModifiers)
            appendLog(transport.type.code, "KEY >> [$prefix$label]", LogSeverity.TX)
        }

        scope.launch {
            sendSingleStroke(transport, HidKeyStroke(activeModifiers, keyCode), speed, null)
        }
    }

    fun sendVirtualChar(ch: Char, activeModifiers: Int) {
        val transport = connectedTransportOrWarn() ?: return
        val layout = _keyboardLayout.value
        val speed = _speedProfile.value

        val hasShortcutModifier = (activeModifiers and (
            HidKeyCodes.MOD_LCTRL or HidKeyCodes.MOD_RCTRL or
                HidKeyCodes.MOD_LALT or HidKeyCodes.MOD_LGUI or HidKeyCodes.MOD_RGUI
            )) != 0

        if (hasShortcutModifier) {
            val baseKey = HidKeyCodes.resolveKey(ch.uppercaseChar().toString())
                ?: KeyboardLayoutEngine.strokesForChar(ch, layout).firstOrNull()?.keyCode
                ?: return
            val label = "${formatModifierPrefix(activeModifiers)}${ch.uppercaseChar()}"
            scope.launch {
                val ok = sendSingleStroke(
                    transport,
                    HidKeyStroke(activeModifiers, baseKey),
                    speed,
                    label
                )
                if (ok && !_hexTraceEnabled.value) {
                    appendLog(transport.type.code, "KEY >> [$label]", LogSeverity.TX)
                }
            }
            return
        }

        val effectiveChar = if ((activeModifiers and (HidKeyCodes.MOD_LSHIFT or HidKeyCodes.MOD_RSHIFT)) != 0 &&
            ch in 'a'..'z'
        ) {
            ch.uppercaseChar()
        } else {
            ch
        }

        val baseStrokes = KeyboardLayoutEngine.strokesForChar(effectiveChar, layout)
        val extraMods = activeModifiers and (
            HidKeyCodes.MOD_LSHIFT or HidKeyCodes.MOD_RSHIFT or HidKeyCodes.MOD_RALT
            )
        val strokes = if (baseStrokes.isNotEmpty()) {
            if (extraMods != 0) {
                baseStrokes.map { it.copy(modifierMask = it.modifierMask or extraMods) }
            } else {
                baseStrokes
            }
        } else {
            return
        }

        _liveEchoBuffer.value += effectiveChar

        scope.launch {
            for (s in strokes) {
                if (!sendSingleStroke(transport, s, speed, null)) return@launch
            }
        }
    }

    private fun connectedTransportOrWarn(): HidTransport? {
        val transport = transportFor(_activeTransportType.value)
        if (transport.state.value.status == ConnectionStatus.CONNECTED) return transport
        val msg = "Sin conexión (${transport.type.code}) — enlaza en [HID] o usa [SIM]"
        if (_logs.value.lastOrNull()?.message != msg) {
            appendLog("LINK", msg, LogSeverity.WARN)
        }
        return null
    }

    private fun formatModifierPrefix(mask: Int): String = buildString {
        if ((mask and (HidKeyCodes.MOD_LCTRL or HidKeyCodes.MOD_RCTRL)) != 0) append("CTRL+")
        if ((mask and HidKeyCodes.MOD_LALT) != 0) append("ALT+")
        if ((mask and HidKeyCodes.MOD_RALT) != 0) append("ALTGR+")
        if ((mask and (HidKeyCodes.MOD_LSHIFT or HidKeyCodes.MOD_RSHIFT)) != 0) append("SHIFT+")
        if ((mask and (HidKeyCodes.MOD_LGUI or HidKeyCodes.MOD_RGUI)) != 0) append("WIN+")
    }

    fun abortInjection() {
        val wasRunning = injectionJob?.isActive == true
        injectionJob?.cancel()
        injectionJob = null
        _progress.value = InjectionProgress()
        scope.launch {
            try {
                transportFor(_activeTransportType.value).releaseAll()
            } catch (_: Exception) {
            }
            if (wasRunning) {
                appendLog("PANIC", "ABORTADO — Reporte HID 0x00 enviado", LogSeverity.WARN)
            }
        }
    }

    private suspend fun sendSingleStroke(
        transport: HidTransport,
        stroke: HidKeyStroke,
        speed: SpeedProfile,
        comboLabel: String?
    ): Boolean {
        val press = HidDescriptors.buildKeyboardReport(stroke.modifierMask, stroke.keyCode)
        if (!transport.sendReport(press)) return false
        if (_hexTraceEnabled.value && comboLabel != null) {
            appendLog(
                transport.type.code,
                "COMBO [$comboLabel]",
                LogSeverity.TX,
                HidDescriptors.formatHex(press)
            )
        } else if (_hexTraceEnabled.value && transport.type == TransportType.SIMULATOR) {
            // Keep simulator hex compact by logging first stroke or combos without flooding UI
        }
        delay(speed.keyHoldMs)
        val release = HidDescriptors.releaseReport()
        if (!transport.sendReport(release)) return false
        delay(speed.interKeyMs)
        return true
    }

    fun clearLogs() {
        _logs.value = emptyList()
        appendLog("SYS", "Consola limpiada", LogSeverity.INFO)
    }

    fun appendLog(
        source: String,
        message: String,
        severity: LogSeverity,
        hexFrame: String? = null
    ) {
        val entry = TerminalLogEntry(
            id = logSeq.getAndIncrement(),
            timestamp = timeFormat.format(Date()),
            source = source,
            message = message,
            severity = severity,
            hexFrame = hexFrame
        )
        val current = _logs.value
        _logs.value = (current + entry).takeLast(300)
    }
}
