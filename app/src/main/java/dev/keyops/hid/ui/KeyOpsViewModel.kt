package dev.keyops.hid.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import dev.keyops.hid.KeyOpsApp
import dev.keyops.hid.data.UserPreferences
import dev.keyops.hid.hid.TransportSnapshot
import dev.keyops.hid.model.BondedHost
import dev.keyops.hid.model.ExecutionMode
import dev.keyops.hid.model.InjectionProgress
import dev.keyops.hid.model.KeyboardLayout
import dev.keyops.hid.model.LogSeverity
import dev.keyops.hid.model.ScriptCategory
import dev.keyops.hid.model.ScriptEntry
import dev.keyops.hid.model.SerialBridgeProtocol
import dev.keyops.hid.model.SpeedProfile
import dev.keyops.hid.model.TargetOs
import dev.keyops.hid.model.TerminalLogEntry
import dev.keyops.hid.model.TerminalThemeMode
import dev.keyops.hid.model.TransportType
import dev.keyops.hid.model.UsbGadgetDiagnostics
import dev.keyops.hid.model.UsbSerialDeviceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class TerminalTab(val code: String, val label: String) {
    TTY("TTY", "TERMINAL"),
    LIBRARY("CMD", "COMANDOS"),
    LINK("HID", "ENLACE"),
    LOGS("IO", "LOGS")
}

enum class HackerKeyLayer(val label: String) {
    QWERTY("QWERTY"),
    SYMBOLS("!@#"),
    FN_NAV("F1-F12"),
    MOUSE("MOUSE"),
    MACROS("MACROS")
}

class KeyOpsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as KeyOpsApp
    private val repository = app.repository
    private val coordinator = app.coordinator

    private val _themeMode = MutableStateFlow(repository.loadPreferences().themeMode)
    val themeMode: StateFlow<TerminalThemeMode> = _themeMode.asStateFlow()

    private val _activeTab = MutableStateFlow(TerminalTab.TTY)
    val activeTab: StateFlow<TerminalTab> = _activeTab.asStateFlow()

    private val _keyboardLayer = MutableStateFlow(HackerKeyLayer.QWERTY)
    val keyboardLayer: StateFlow<HackerKeyLayer> = _keyboardLayer.asStateFlow()

    private val _latchedModifiers = MutableStateFlow(0)
    val latchedModifiers: StateFlow<Int> = _latchedModifiers.asStateFlow()

    private val _scripts = MutableStateFlow(repository.loadScripts())
    val scripts: StateFlow<List<ScriptEntry>> = _scripts.asStateFlow()

    private val _selectedScriptId = MutableStateFlow(_scripts.value.firstOrNull()?.id)
    val selectedScriptId: StateFlow<String?> = _selectedScriptId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ScriptCategory?>(null)
    val selectedCategory: StateFlow<ScriptCategory?> = _selectedCategory.asStateFlow()

    private val _favoritesOnly = MutableStateFlow(false)
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    private val _quickInput = MutableStateFlow("")
    val quickInput: StateFlow<String> = _quickInput.asStateFlow()

    private val _serialProtocol = MutableStateFlow(SerialBridgeProtocol.CH9329)
    val serialProtocol: StateFlow<SerialBridgeProtocol> = _serialProtocol.asStateFlow()

    private val _serialBaud = MutableStateFlow(9600)
    val serialBaud: StateFlow<Int> = _serialBaud.asStateFlow()

    val activeTransportType: StateFlow<TransportType> = coordinator.activeTransportType
    val transportSnapshot: StateFlow<TransportSnapshot> = coordinator.transportSnapshot
    val keyboardLayout: StateFlow<KeyboardLayout> = coordinator.keyboardLayout
    val speedProfile: StateFlow<SpeedProfile> = coordinator.speedProfile
    val hexTraceEnabled: StateFlow<Boolean> = coordinator.hexTraceEnabled
    val liveEchoBuffer: StateFlow<String> = coordinator.liveEchoBuffer
    val progress: StateFlow<InjectionProgress> = coordinator.progress
    val logs: StateFlow<List<TerminalLogEntry>> = coordinator.logs
    val bondedHosts: StateFlow<List<BondedHost>> = coordinator.bondedHosts
    val usbSerialDevices: StateFlow<List<UsbSerialDeviceInfo>> = coordinator.usbSerialDevices
    val usbGadgetDiagnostics: StateFlow<UsbGadgetDiagnostics> = coordinator.usbGadgetDiagnostics

    fun selectTab(tab: TerminalTab) {
        _activeTab.value = tab
    }

    fun selectKeyboardLayer(layer: HackerKeyLayer) {
        _keyboardLayer.value = layer
    }

    fun toggleModifier(modifierMask: Int) {
        _latchedModifiers.value = _latchedModifiers.value xor modifierMask
    }

    fun onVirtualKeyPress(label: String, keyCode: Int) {
        val mods = _latchedModifiers.value
        coordinator.sendVirtualKey(label, keyCode, mods)
        if (mods != 0) _latchedModifiers.value = 0
    }

    fun onVirtualCharPress(ch: Char) {
        val mods = _latchedModifiers.value
        coordinator.sendVirtualChar(ch, mods)
        if (mods != 0) _latchedModifiers.value = 0
    }

    fun selectScript(scriptId: String) {
        _selectedScriptId.value = scriptId
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: ScriptCategory?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

    fun toggleFavoritesOnly() {
        _favoritesOnly.value = !_favoritesOnly.value
    }

    fun setQuickInput(text: String) {
        _quickInput.value = text
    }

    fun cycleTheme() {
        val all = TerminalThemeMode.entries
        val next = all[(all.indexOf(_themeMode.value) + 1) % all.size]
        setTheme(next)
    }

    fun setTheme(mode: TerminalThemeMode) {
        _themeMode.value = mode
        persistPrefs()
    }

    fun cycleKeyboardLayout() {
        val all = KeyboardLayout.entries
        val next = all[(all.indexOf(keyboardLayout.value) + 1) % all.size]
        setKeyboardLayout(next)
    }

    fun setKeyboardLayout(layout: KeyboardLayout) {
        coordinator.setKeyboardLayout(layout)
        persistPrefs()
    }

    fun setSpeedProfile(profile: SpeedProfile) {
        coordinator.setSpeedProfile(profile)
        persistPrefs()
    }

    fun setHexTraceEnabled(enabled: Boolean) {
        coordinator.setHexTraceEnabled(enabled)
        persistPrefs()
    }

    fun selectTransport(type: TransportType) {
        coordinator.selectTransport(type)
        persistPrefs()
    }

    fun toggleSimulatorQuick() {
        if (activeTransportType.value == TransportType.SIMULATOR) {
            selectTransport(TransportType.BLUETOOTH_HID)
        } else {
            selectTransport(TransportType.SIMULATOR)
        }
    }

    fun initializeActiveTransport() {
        coordinator.initializeActiveTransport()
    }

    fun disconnectActiveTransport() {
        coordinator.disconnectActiveTransport()
    }

    fun connectBluetoothHost(address: String) {
        coordinator.connectBluetoothHost(address)
        persistPrefs()
    }

    fun onBluetoothPermissionsGranted() {
        coordinator.appendLog("BT-HID", "Permisos Bluetooth concedidos", LogSeverity.SUCCESS)
        refreshHardwareProbes()
        if (activeTransportType.value == TransportType.BLUETOOTH_HID) {
            coordinator.initializeActiveTransport()
        }
    }

    fun hasBluetoothPermissions(): Boolean = coordinator.bluetoothTransport.hasRequiredPermissions()

    fun refreshHardwareProbes() {
        coordinator.refreshHardwareProbes()
    }

    fun setupUsbGadgetConfigFs() {
        coordinator.setupUsbGadgetConfigFs()
        persistPrefs()
    }

    fun connectUsbSerialDevice(deviceId: Int) {
        coordinator.connectUsbSerialDevice(deviceId)
        persistPrefs()
    }

    fun setSerialConfig(protocol: SerialBridgeProtocol, baudRate: Int) {
        _serialProtocol.value = protocol
        _serialBaud.value = baudRate
        coordinator.setSerialProtocol(protocol, baudRate)
    }

    fun injectScript(script: ScriptEntry, dryRun: Boolean = false) {
        _selectedScriptId.value = script.id
        incrementUsage(script.id)
        coordinator.injectScript(script, dryRunOverride = dryRun)
    }

    fun sendQuickLine(appendEnter: Boolean = true) {
        val line = _quickInput.value
        if (line.isBlank()) return
        coordinator.sendQuickLine(line, appendEnter = appendEnter)
        _quickInput.value = ""
    }

    fun sendQuickCombo(label: String, modifierMask: Int, keyCode: Int) {
        coordinator.sendQuickCombo(label, modifierMask, keyCode)
    }

    fun sendMouseMove(dx: Int, dy: Int, wheel: Int = 0) {
        coordinator.sendMouseMove(dx, dy, wheel)
    }

    fun sendMouseClick(buttonMask: Int) {
        coordinator.sendMouseClick(buttonMask)
    }

    fun injectClipboardText(rawText: String, appendEnter: Boolean = false) {
        coordinator.injectClipboardText(rawText, appendEnter)
    }

    fun abortInjection() {
        coordinator.abortInjection()
    }

    fun clearLogs() {
        coordinator.clearLogs()
    }

    fun logWarning(source: String, msg: String) {
        coordinator.appendLog(source, msg, LogSeverity.WARN)
    }

    fun toggleFavorite(scriptId: String) {
        val updated = _scripts.value.map {
            if (it.id == scriptId) it.copy(favorite = !it.favorite) else it
        }
        _scripts.value = updated
        repository.saveScripts(updated)
    }

    private fun incrementUsage(scriptId: String) {
        val updated = _scripts.value.map {
            if (it.id == scriptId) it.copy(usageCount = it.usageCount + 1) else it
        }
        _scripts.value = updated
        repository.saveScripts(updated)
    }

    fun saveScript(
        existingId: String?,
        name: String,
        category: ScriptCategory,
        targetOs: TargetOs,
        mode: ExecutionMode,
        payload: String,
        description: String,
        requiresAdminHint: Boolean
    ) {
        val cleanName = name.trim().ifEmpty { "Comando Sin Título" }
        val updated = if (existingId != null && _scripts.value.any { it.id == existingId }) {
            _scripts.value.map { item ->
                if (item.id == existingId) {
                    item.copy(
                        name = cleanName,
                        category = category,
                        targetOs = targetOs,
                        mode = mode,
                        payload = payload,
                        description = description.trim(),
                        requiresAdminHint = requiresAdminHint
                    )
                } else {
                    item
                }
            }
        } else {
            val newId = "usr_${UUID.randomUUID().toString().take(8)}"
            val created = ScriptEntry(
                id = newId,
                name = cleanName,
                category = category,
                targetOs = targetOs,
                mode = mode,
                payload = payload,
                description = description.trim(),
                requiresAdminHint = requiresAdminHint,
                favorite = true,
                isBuiltIn = false
            )
            _selectedScriptId.value = newId
            listOf(created) + _scripts.value
        }
        _scripts.value = updated
        repository.saveScripts(updated)
        coordinator.appendLog("CMD", "Guardado: $cleanName", LogSeverity.SUCCESS)
    }

    fun duplicateScript(script: ScriptEntry) {
        val newId = "dup_${UUID.randomUUID().toString().take(8)}"
        val copy = script.copy(
            id = newId,
            name = "${script.name} (Copia)",
            isBuiltIn = false,
            usageCount = 0
        )
        val updated = listOf(copy) + _scripts.value
        _scripts.value = updated
        _selectedScriptId.value = newId
        repository.saveScripts(updated)
        coordinator.appendLog("CMD", "Duplicado: ${copy.name}", LogSeverity.INFO)
    }

    fun deleteScript(scriptId: String) {
        val target = _scripts.value.firstOrNull { it.id == scriptId } ?: return
        val updated = _scripts.value.filterNot { it.id == scriptId }
        _scripts.value = updated
        if (_selectedScriptId.value == scriptId) {
            _selectedScriptId.value = updated.firstOrNull()?.id
        }
        repository.saveScripts(updated)
        coordinator.appendLog("CMD", "Eliminado: ${target.name}", LogSeverity.WARN)
    }

    fun resetBuiltInScripts() {
        val updated = repository.resetBuiltInDefaults(_scripts.value)
        _scripts.value = updated
        coordinator.appendLog("CMD", "Scripts base restaurados", LogSeverity.SUCCESS)
    }

    fun exportArchiveJson(): String = repository.exportArchiveJson(_scripts.value)

    fun importScriptsText(rawText: String, fallbackName: String): Int {
        return try {
            val imported = repository.importPayload(rawText, fallbackName)
            if (imported.isEmpty()) return 0
            val existingIds = _scripts.value.mapTo(HashSet()) { it.id }
            val fresh = imported.map {
                if (it.id in existingIds) {
                    it.copy(id = "imp_${UUID.randomUUID().toString().take(8)}")
                } else {
                    it
                }
            }
            val updated = fresh + _scripts.value
            _scripts.value = updated
            _selectedScriptId.value = fresh.firstOrNull()?.id
            repository.saveScripts(updated)
            coordinator.appendLog("IO", "Importados ${fresh.size} scripts", LogSeverity.SUCCESS)
            fresh.size
        } catch (e: Exception) {
            coordinator.appendLog("IO", "Error importando: ${e.message}", LogSeverity.ERROR)
            0
        }
    }

    private fun persistPrefs() {
        repository.savePreferences(
            UserPreferences(
                themeMode = _themeMode.value,
                keyboardLayout = keyboardLayout.value,
                speedProfile = speedProfile.value,
                preferredTransport = activeTransportType.value,
                hexTraceEnabled = hexTraceEnabled.value
            )
        )
    }
}
