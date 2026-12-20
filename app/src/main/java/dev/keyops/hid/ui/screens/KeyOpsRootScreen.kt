package dev.keyops.hid.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keyops.hid.model.ScriptEntry
import dev.keyops.hid.ui.KeyOpsViewModel
import dev.keyops.hid.ui.TerminalTab
import dev.keyops.hid.ui.components.ScriptEditorDialog
import dev.keyops.hid.ui.components.TacticalTopBar
import dev.keyops.hid.ui.theme.LocalTerminalPalette

@Composable
fun KeyOpsRootScreen(
    viewModel: KeyOpsViewModel,
    onRequestBluetoothPermissions: () -> Unit,
    onMakeBluetoothDiscoverable: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    val p = LocalTerminalPalette.current
    val configuration = LocalConfiguration.current

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val scripts by viewModel.scripts.collectAsStateWithLifecycle()
    val selectedScriptId by viewModel.selectedScriptId.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
    val quickInput by viewModel.quickInput.collectAsStateWithLifecycle()
    val liveEchoBuffer by viewModel.liveEchoBuffer.collectAsStateWithLifecycle()
    val keyboardLayer by viewModel.keyboardLayer.collectAsStateWithLifecycle()
    val latchedModifiers by viewModel.latchedModifiers.collectAsStateWithLifecycle()
    val activeTransport by viewModel.activeTransportType.collectAsStateWithLifecycle()
    val snapshot by viewModel.transportSnapshot.collectAsStateWithLifecycle()
    val layout by viewModel.keyboardLayout.collectAsStateWithLifecycle()
    val speedProfile by viewModel.speedProfile.collectAsStateWithLifecycle()
    val hexTraceEnabled by viewModel.hexTraceEnabled.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val bondedHosts by viewModel.bondedHosts.collectAsStateWithLifecycle()
    val usbSerialDevices by viewModel.usbSerialDevices.collectAsStateWithLifecycle()
    val usbGadgetDiagnostics by viewModel.usbGadgetDiagnostics.collectAsStateWithLifecycle()
    val serialProtocol by viewModel.serialProtocol.collectAsStateWithLifecycle()
    val serialBaud by viewModel.serialBaud.collectAsStateWithLifecycle()

    var showEditor by remember { mutableStateOf(false) }
    var editingScript by remember { mutableStateOf<ScriptEntry?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(p.voidBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            maxHeight < 500.dp

        Column(modifier = Modifier.fillMaxSize()) {
            TacticalTopBar(
                activeTab = activeTab,
                snapshot = snapshot,
                layout = layout,
                progress = progress,
                compact = isLandscape,
                onSelectTab = viewModel::selectTab,
                onToggleSimQuick = viewModel::toggleSimulatorQuick,
                onCycleLayout = viewModel::cycleKeyboardLayout,
                onCycleTheme = viewModel::cycleTheme,
                onAbort = viewModel::abortInjection
            )

            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    TerminalTab.TTY -> LiveTtyScreen(
                        quickInput = quickInput,
                        liveEchoBuffer = liveEchoBuffer,
                        logs = logs,
                        scripts = scripts,
                        keyboardLayer = keyboardLayer,
                        latchedModifiers = latchedModifiers,
                        isCompactLandscape = isLandscape,
                        onQuickInputChange = viewModel::setQuickInput,
                        onSendLine = viewModel::sendQuickLine,
                        onInjectClipboard = { viewModel.injectClipboardText(it) },
                        onSelectLayer = viewModel::selectKeyboardLayer,
                        onToggleModifier = viewModel::toggleModifier,
                        onVirtualCharPress = viewModel::onVirtualCharPress,
                        onVirtualKeyPress = viewModel::onVirtualKeyPress,
                        onSendCombo = viewModel::sendQuickCombo,
                        onMouseMove = { dx, dy, wheel -> viewModel.sendMouseMove(dx, dy, wheel) },
                        onMouseClick = viewModel::sendMouseClick,
                        onInjectScript = { viewModel.injectScript(it, dryRun = false) },
                        onOpenAllCommands = { viewModel.selectTab(TerminalTab.LIBRARY) }
                    )

                    TerminalTab.LIBRARY -> LibraryScreen(
                        scripts = scripts,
                        selectedScriptId = selectedScriptId,
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        favoritesOnly = favoritesOnly,
                        isCompactLandscape = isLandscape,
                        onSearchChange = viewModel::setSearchQuery,
                        onCategorySelect = viewModel::selectCategory,
                        onToggleFavoritesOnly = viewModel::toggleFavoritesOnly,
                        onSelectScript = {
                            viewModel.selectScript(
                                if (selectedScriptId == it.id) "" else it.id
                            )
                        },
                        onInjectScript = {
                            viewModel.injectScript(it, dryRun = false)
                            viewModel.selectTab(TerminalTab.TTY)
                        },
                        onDryRunScript = {
                            viewModel.injectScript(it, dryRun = true)
                            viewModel.selectTab(TerminalTab.TTY)
                        },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onNewScript = {
                            editingScript = null
                            showEditor = true
                        },
                        onEditScript = {
                            editingScript = it
                            showEditor = true
                        },
                        onDuplicateScript = viewModel::duplicateScript,
                        onDeleteScript = { viewModel.deleteScript(it.id) }
                    )

                    TerminalTab.LINK -> LinkHidScreen(
                        activeTransport = activeTransport,
                        snapshot = snapshot,
                        keyboardLayout = layout,
                        speedProfile = speedProfile,
                        hasBtPermissions = viewModel.hasBluetoothPermissions(),
                        bondedHosts = bondedHosts,
                        usbGadgetDiagnostics = usbGadgetDiagnostics,
                        usbSerialDevices = usbSerialDevices,
                        serialProtocol = serialProtocol,
                        serialBaud = serialBaud,
                        onSelectTransport = viewModel::selectTransport,
                        onInitializeTransport = viewModel::initializeActiveTransport,
                        onDisconnectTransport = viewModel::disconnectActiveTransport,
                        onRequestBtPermissions = onRequestBluetoothPermissions,
                        onOpenAppSettings = onOpenAppSettings,
                        onMakeBtDiscoverable = onMakeBluetoothDiscoverable,
                        onConnectBtHost = viewModel::connectBluetoothHost,
                        onRefreshProbes = viewModel::refreshHardwareProbes,
                        onSetupUsbGadget = viewModel::setupUsbGadgetConfigFs,
                        onConnectUsbSerial = viewModel::connectUsbSerialDevice,
                        onSelectSerialConfig = viewModel::setSerialConfig,
                        onSelectLayout = viewModel::setKeyboardLayout,
                        onSelectSpeed = viewModel::setSpeedProfile
                    )

                    TerminalTab.LOGS -> LogsIoScreen(
                        logs = logs,
                        hexTraceEnabled = hexTraceEnabled,
                        onToggleHexTrace = viewModel::setHexTraceEnabled,
                        onClearLogs = viewModel::clearLogs,
                        onExportJson = viewModel::exportArchiveJson,
                        onImportPayload = viewModel::importScriptsText,
                        onResetDefaults = viewModel::resetBuiltInScripts
                    )
                }
            }
        }
    }

    if (showEditor) {
        ScriptEditorDialog(
            initial = editingScript,
            onDismiss = { showEditor = false },
            onSave = { existingId, name, category, targetOs, mode, payload, description, admin ->
                viewModel.saveScript(existingId, name, category, targetOs, mode, payload, description, admin)
                showEditor = false
            }
        )
    }
}
