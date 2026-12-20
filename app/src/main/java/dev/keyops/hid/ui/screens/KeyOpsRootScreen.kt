package dev.keyops.hid.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keyops.hid.model.LogSeverity
import dev.keyops.hid.model.ScriptEntry
import dev.keyops.hid.model.TerminalLogEntry
import dev.keyops.hid.ui.KeyOpsViewModel
import dev.keyops.hid.ui.TerminalTab
import dev.keyops.hid.ui.components.QuickEmergencyKeyStrip
import dev.keyops.hid.ui.components.ScriptEditorDialog
import dev.keyops.hid.ui.components.TacticalTopBar
import dev.keyops.hid.ui.components.TerminalActionButton
import dev.keyops.hid.ui.components.TerminalBox
import dev.keyops.hid.ui.components.TerminalTag
import dev.keyops.hid.ui.theme.LocalTerminalPalette

@Composable
fun KeyOpsRootScreen(
    viewModel: KeyOpsViewModel,
    onRequestBluetoothPermissions: () -> Unit,
    onMakeBluetoothDiscoverable: () -> Unit
) {
    val p = LocalTerminalPalette.current
    val configuration = LocalConfiguration.current

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val scripts by viewModel.scripts.collectAsStateWithLifecycle()
    val selectedScriptId by viewModel.selectedScriptId.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
    val quickInput by viewModel.quickInput.collectAsStateWithLifecycle()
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

    val selectedScript = remember(scripts, selectedScriptId) {
        scripts.firstOrNull { it.id == selectedScriptId } ?: scripts.firstOrNull()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(p.voidBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            maxWidth >= 660.dp

        Column(modifier = Modifier.fillMaxSize()) {
            TacticalTopBar(
                snapshot = snapshot,
                layout = layout,
                themeMode = themeMode,
                progress = progress,
                compact = isLandscape,
                onTransportClick = { viewModel.selectTab(TerminalTab.LINK) },
                onCycleLayout = viewModel::cycleKeyboardLayout,
                onCycleTheme = viewModel::cycleTheme,
                onAbort = viewModel::abortInjection
            )

            if (isLandscape) {
                // Dual-Pane Tactical Hacker Console (Horizontal / Landscape)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Left Pane: Navigation Tabs + Active Module
                    Column(
                        modifier = Modifier
                            .weight(0.53f)
                            .fillMaxHeight()
                            .border(1.dp, p.border, RoundedCornerShape(4.dp))
                            .background(p.voidBlack)
                    ) {
                        TerminalTabBar(
                            activeTab = activeTab,
                            compact = true,
                            onSelectTab = viewModel::selectTab
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            ActiveTabContent(
                                activeTab = activeTab,
                                isCompactLandscape = true,
                                scripts = scripts,
                                selectedScriptId = selectedScriptId,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                favoritesOnly = favoritesOnly,
                                quickInput = quickInput,
                                activeTransport = activeTransport,
                                snapshot = snapshot,
                                layout = layout,
                                speedProfile = speedProfile,
                                hexTraceEnabled = hexTraceEnabled,
                                logs = logs,
                                bondedHosts = bondedHosts,
                                usbGadgetDiagnostics = usbGadgetDiagnostics,
                                usbSerialDevices = usbSerialDevices,
                                serialProtocol = serialProtocol,
                                serialBaud = serialBaud,
                                viewModel = viewModel,
                                onRequestBluetoothPermissions = onRequestBluetoothPermissions,
                                onMakeBluetoothDiscoverable = onMakeBluetoothDiscoverable,
                                onOpenNewScript = {
                                    editingScript = null
                                    showEditor = true
                                },
                                onOpenEditScript = {
                                    editingScript = it
                                    showEditor = true
                                }
                            )
                        }
                    }

                    // Right Pane: Always-On Live Inspector + Terminal Feed + Quick Prompt
                    LandscapeRightConsolePane(
                        modifier = Modifier
                            .weight(0.47f)
                            .fillMaxHeight(),
                        selectedScript = selectedScript,
                        logs = logs,
                        quickInput = quickInput,
                        onQuickInputChange = viewModel::setQuickInput,
                        onSendQuickLine = viewModel::sendQuickLine,
                        onSendQuickCombo = viewModel::sendQuickCombo,
                        onInjectScript = { viewModel.injectScript(it, dryRun = false) },
                        onDryRunScript = { viewModel.injectScript(it, dryRun = true) },
                        onEditScript = {
                            editingScript = it
                            showEditor = true
                        }
                    )
                }
            } else {
                // Portrait Single-Column Terminal Layout
                Box(modifier = Modifier.weight(1f)) {
                    ActiveTabContent(
                        activeTab = activeTab,
                        isCompactLandscape = false,
                        scripts = scripts,
                        selectedScriptId = selectedScriptId,
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        favoritesOnly = favoritesOnly,
                        quickInput = quickInput,
                        activeTransport = activeTransport,
                        snapshot = snapshot,
                        layout = layout,
                        speedProfile = speedProfile,
                        hexTraceEnabled = hexTraceEnabled,
                        logs = logs,
                        bondedHosts = bondedHosts,
                        usbGadgetDiagnostics = usbGadgetDiagnostics,
                        usbSerialDevices = usbSerialDevices,
                        serialProtocol = serialProtocol,
                        serialBaud = serialBaud,
                        viewModel = viewModel,
                        onRequestBluetoothPermissions = onRequestBluetoothPermissions,
                        onMakeBluetoothDiscoverable = onMakeBluetoothDiscoverable,
                        onOpenNewScript = {
                            editingScript = null
                            showEditor = true
                        },
                        onOpenEditScript = {
                            editingScript = it
                            showEditor = true
                        }
                    )
                }

                // Mini Telemetry Strip in Portrait
                val latestLog = logs.lastOrNull()
                if (latestLog != null && activeTab != TerminalTab.LOGS) {
                    val msgColor = when (latestLog.severity) {
                        LogSeverity.TX -> p.accent
                        LogSeverity.SUCCESS -> p.success
                        LogSeverity.WARN -> p.warning
                        LogSeverity.ERROR -> p.danger
                        LogSeverity.INFO -> p.textMuted
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(p.panelBg)
                            .border(0.75.dp, p.border)
                            .clickable { viewModel.selectTab(TerminalTab.LOGS) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "> [${latestLog.source}] ${latestLog.message}",
                            color = msgColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                TerminalTabBar(
                    activeTab = activeTab,
                    compact = false,
                    onSelectTab = viewModel::selectTab
                )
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

@Composable
private fun ActiveTabContent(
    activeTab: TerminalTab,
    isCompactLandscape: Boolean,
    scripts: List<ScriptEntry>,
    selectedScriptId: String?,
    searchQuery: String,
    selectedCategory: dev.keyops.hid.model.ScriptCategory?,
    favoritesOnly: Boolean,
    quickInput: String,
    activeTransport: dev.keyops.hid.model.TransportType,
    snapshot: dev.keyops.hid.hid.TransportSnapshot,
    layout: dev.keyops.hid.model.KeyboardLayout,
    speedProfile: dev.keyops.hid.model.SpeedProfile,
    hexTraceEnabled: Boolean,
    logs: List<TerminalLogEntry>,
    bondedHosts: List<dev.keyops.hid.model.BondedHost>,
    usbGadgetDiagnostics: dev.keyops.hid.model.UsbGadgetDiagnostics,
    usbSerialDevices: List<dev.keyops.hid.model.UsbSerialDeviceInfo>,
    serialProtocol: dev.keyops.hid.model.SerialBridgeProtocol,
    serialBaud: Int,
    viewModel: KeyOpsViewModel,
    onRequestBluetoothPermissions: () -> Unit,
    onMakeBluetoothDiscoverable: () -> Unit,
    onOpenNewScript: () -> Unit,
    onOpenEditScript: (ScriptEntry) -> Unit
) {
    when (activeTab) {
        TerminalTab.LIBRARY -> LibraryScreen(
            scripts = scripts,
            selectedScriptId = selectedScriptId,
            searchQuery = searchQuery,
            selectedCategory = selectedCategory,
            favoritesOnly = favoritesOnly,
            isCompactLandscape = isCompactLandscape,
            onSearchChange = viewModel::setSearchQuery,
            onCategorySelect = viewModel::selectCategory,
            onToggleFavoritesOnly = viewModel::toggleFavoritesOnly,
            onSelectScript = { viewModel.selectScript(it.id) },
            onInjectScript = { viewModel.injectScript(it, dryRun = false) },
            onDryRunScript = { viewModel.injectScript(it, dryRun = true) },
            onToggleFavorite = viewModel::toggleFavorite,
            onNewScript = onOpenNewScript,
            onEditScript = onOpenEditScript,
            onDuplicateScript = viewModel::duplicateScript,
            onDeleteScript = { viewModel.deleteScript(it.id) }
        )

        TerminalTab.TTY -> LiveTtyScreen(
            quickInput = quickInput,
            logs = logs,
            onQuickInputChange = viewModel::setQuickInput,
            onSendLine = viewModel::sendQuickLine,
            onSendCombo = viewModel::sendQuickCombo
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

@Composable
private fun TerminalTabBar(
    activeTab: TerminalTab,
    compact: Boolean,
    onSelectTab: (TerminalTab) -> Unit
) {
    val p = LocalTerminalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.panelBg)
            .border(1.dp, p.border)
            .padding(horizontal = 4.dp, vertical = if (compact) 3.dp else 5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TerminalTab.entries.forEach { tab ->
            val selected = tab == activeTab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (selected) p.accent else p.voidBlack)
                    .border(
                        1.dp,
                        if (selected) p.accent else p.border,
                        RoundedCornerShape(3.dp)
                    )
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = if (compact) 5.dp else 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (compact) "> ${tab.code}" else "> ${tab.label}",
                    color = if (selected) p.voidBlack else p.textPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 10.sp else 11.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LandscapeRightConsolePane(
    modifier: Modifier,
    selectedScript: ScriptEntry?,
    logs: List<TerminalLogEntry>,
    quickInput: String,
    onQuickInputChange: (String) -> Unit,
    onSendQuickLine: (Boolean) -> Unit,
    onSendQuickCombo: (String, Int, Int) -> Unit,
    onInjectScript: (ScriptEntry) -> Unit,
    onDryRunScript: (ScriptEntry) -> Unit,
    onEditScript: (ScriptEntry) -> Unit
) {
    val p = LocalTerminalPalette.current
    val logState = rememberLazyListState()

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            logState.animateScrollToItem(logs.lastIndex)
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Inspector for currently highlighted script
        TerminalBox(
            title = selectedScript?.let { "PAYLOAD · ${it.name.take(26)}" } ?: "INSPECTOR",
            accentBorder = true,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.45f)
        ) {
            if (selectedScript == null) {
                Text(
                    text = "> Selecciona un script en la izquierda para inspeccionar su código.",
                    color = p.textMuted,
                    fontSize = 11.sp
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TerminalTag(selectedScript.targetOs.badge, p.accent)
                    TerminalTag(selectedScript.mode.code, p.accentDim)
                    TerminalTag(selectedScript.category.code, p.textMuted)
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(p.voidBlack)
                        .border(0.75.dp, p.border, RoundedCornerShape(3.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(6.dp)
                ) {
                    Text(
                        text = selectedScript.payload,
                        color = p.accent,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    TerminalActionButton(
                        text = "▶ INYECTAR",
                        filled = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onInjectScript(selectedScript) }
                    )
                    TerminalActionButton(
                        text = "SIM",
                        color = p.accentDim,
                        onClick = { onDryRunScript(selectedScript) }
                    )
                    TerminalActionButton(
                        text = "EDIT",
                        color = p.textPrimary,
                        onClick = { onEditScript(selectedScript) }
                    )
                }
            }
        }

        // Live Console Feed + Instant Prompt + Emergency Strip
        TerminalBox(
            title = "TTY LIVE STREAM & PROMPT",
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.55f)
        ) {
            LazyColumn(
                state = logState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(p.voidBlack)
                    .border(0.75.dp, p.border, RoundedCornerShape(3.dp))
                    .padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(logs.takeLast(60), key = { it.id }) { entry ->
                    val c = when (entry.severity) {
                        LogSeverity.TX -> p.accent
                        LogSeverity.SUCCESS -> p.success
                        LogSeverity.WARN -> p.warning
                        LogSeverity.ERROR -> p.danger
                        LogSeverity.INFO -> p.textMuted
                    }
                    Text(
                        text = "[${entry.source}] ${entry.message}" +
                            (entry.hexFrame?.let { " | $it" } ?: ""),
                        color = c,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(5.dp))
            QuickEmergencyKeyStrip(onKeyPress = onSendQuickCombo)
            Spacer(Modifier.height(5.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(3.dp))
                        .background(p.voidBlack)
                        .border(1.dp, p.borderBright, RoundedCornerShape(3.dp))
                        .padding(horizontal = 7.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$",
                        color = p.accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.width(5.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (quickInput.isEmpty()) {
                            Text(
                                text = "comando rápido...",
                                color = p.textMuted.copy(alpha = 0.6f),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        }
                        BasicTextField(
                            value = quickInput,
                            onValueChange = onQuickInputChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = p.textPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            cursorBrush = SolidColor(p.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onSendQuickLine(true) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                TerminalActionButton(
                    text = "TX ↵",
                    filled = true,
                    enabled = quickInput.isNotBlank(),
                    onClick = { onSendQuickLine(true) }
                )
            }
        }
    }
}
