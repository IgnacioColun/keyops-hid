package dev.keyops.hid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keyops.hid.hid.TransportSnapshot
import dev.keyops.hid.model.BondedHost
import dev.keyops.hid.model.ConnectionStatus
import dev.keyops.hid.model.KeyboardLayout
import dev.keyops.hid.model.SerialBridgeProtocol
import dev.keyops.hid.model.SpeedProfile
import dev.keyops.hid.model.TransportType
import dev.keyops.hid.model.UsbGadgetDiagnostics
import dev.keyops.hid.model.UsbSerialDeviceInfo
import dev.keyops.hid.ui.components.TerminalActionButton
import dev.keyops.hid.ui.components.TerminalBox
import dev.keyops.hid.ui.components.TerminalTag
import dev.keyops.hid.ui.theme.LocalTerminalPalette

@Composable
fun LinkHidScreen(
    activeTransport: TransportType,
    snapshot: TransportSnapshot,
    keyboardLayout: KeyboardLayout,
    speedProfile: SpeedProfile,
    hasBtPermissions: Boolean,
    bondedHosts: List<BondedHost>,
    usbGadgetDiagnostics: UsbGadgetDiagnostics,
    usbSerialDevices: List<UsbSerialDeviceInfo>,
    serialProtocol: SerialBridgeProtocol,
    serialBaud: Int,
    onSelectTransport: (TransportType) -> Unit,
    onInitializeTransport: () -> Unit,
    onDisconnectTransport: () -> Unit,
    onRequestBtPermissions: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onMakeBtDiscoverable: () -> Unit,
    onConnectBtHost: (String) -> Unit,
    onRefreshProbes: () -> Unit,
    onSetupUsbGadget: () -> Unit,
    onConnectUsbSerial: (Int) -> Unit,
    onSelectSerialConfig: (SerialBridgeProtocol, Int) -> Unit,
    onSelectLayout: (KeyboardLayout) -> Unit,
    onSelectSpeed: (SpeedProfile) -> Unit
) {
    val p = LocalTerminalPalette.current
    val usbOrder = listOf(
        TransportType.USB_GADGET,
        TransportType.USB_SERIAL_BRIDGE,
        TransportType.BLUETOOTH_HID,
        TransportType.SIMULATOR
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Permissions & Hardware Readiness Checklist
        TerminalBox(title = "PERMISOS & HARDWARE") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasBtPermissions) "Bluetooth/Notif: CONCEDIDOS" else "Bluetooth/Notif: PENDIENTES",
                        color = if (hasBtPermissions) p.success else p.warning,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                    Text(
                        text = if (usbGadgetDiagnostics.hasSu) "ROOT: SI" else "ROOT: NO",
                        color = if (usbGadgetDiagnostics.hasSu) p.success else p.textMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!hasBtPermissions) {
                        TerminalActionButton(
                            text = "CONCEDER PERMISOS",
                            filled = true,
                            color = p.warning,
                            modifier = Modifier.weight(1f),
                            onClick = onRequestBtPermissions
                        )
                    }
                    TerminalActionButton(
                        text = "SONDEAR HARDWARE",
                        modifier = Modifier.weight(1f),
                        onClick = onRefreshProbes
                    )
                    TerminalActionButton(
                        text = "AJUSTES APP",
                        color = p.textMuted,
                        onClick = onOpenAppSettings
                    )
                }
            }
        }

        // USB-First Transport Selector
        TerminalBox(title = "ENLACE HID (USB PRIORITARIO)", accentBorder = true) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                usbOrder.forEach { t ->
                    val isSelected = activeTransport == t
                    val subtitle = when (t) {
                        TransportType.USB_GADGET -> "Cable USB directo en BIOS/WinRE/OOBE (requiere root + kernel HID)"
                        TransportType.USB_SERIAL_BRIDGE -> "Cable USB-OTG + CH9329/RP2040 para BIOS/PC sin root"
                        TransportType.BLUETOOTH_HID -> "Teclado + Touchpad Bluetooth nativo (sin root, Android 9+)"
                        TransportType.SIMULATOR -> "Modo prueba local sin PC conectado"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (isSelected) p.surfaceElevated else p.voidBlack)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) p.accent else p.border,
                                shape = RoundedCornerShape(3.dp)
                            )
                            .clickable { onSelectTransport(t) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${if (isSelected) "▶" else " "} ${t.label}",
                                color = p.textPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = subtitle,
                                color = p.textMuted,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                        TerminalTag(
                            text = if (isSelected) snapshot.status.name else "IDLE",
                            color = if (isSelected && snapshot.status == ConnectionStatus.CONNECTED) p.success else p.textMuted
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TerminalActionButton(
                        text = "[CONECTAR / ACTIVAR]",
                        filled = true,
                        modifier = Modifier.weight(1f),
                        onClick = onInitializeTransport
                    )
                    TerminalActionButton(
                        text = "[DESCONECTAR]",
                        color = p.danger,
                        onClick = onDisconnectTransport
                    )
                }

                Text(
                    text = "ESTADO: ${snapshot.endpointLabel}" +
                        (snapshot.lastError?.let { "\nINFO: $it" } ?: ""),
                    color = if (snapshot.status == ConnectionStatus.ERROR) p.danger else p.textPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
        }

        // USB Gadget Panel
        if (activeTransport == TransportType.USB_GADGET) {
            TerminalBox(title = "USB CABLE DIRECTO (/dev/hidg0)") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = usbGadgetDiagnostics.detail.ifBlank { "Pulsa SONDEAR HARDWARE para revisar root/ConfigFS" },
                        color = p.textPrimary,
                        fontSize = 10.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TerminalActionButton(
                            text = "SONDEAR KERNEL",
                            modifier = Modifier.weight(1f),
                            onClick = onRefreshProbes
                        )
                        TerminalActionButton(
                            text = "MONTAR CONFIGFS",
                            filled = usbGadgetDiagnostics.hasSu && usbGadgetDiagnostics.configFsExists,
                            modifier = Modifier.weight(1f),
                            onClick = onSetupUsbGadget
                        )
                    }
                    Text(
                        text = "Tip BIOS/Formateo: Si tu teléfono no tiene root ni kernel HID, Android bloquea /dev/hidg0 por seguridad del kernel; conecta un módulo CH9329 o RP2040 por USB-OTG para inyectar en BIOS sin root.",
                        color = p.textMuted,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // USB OTG Serial Bridge Panel
        if (activeTransport == TransportType.USB_SERIAL_BRIDGE) {
            TerminalBox(title = "USB-OTG BRIDGE (BIOS SIN ROOT)") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TerminalActionButton(
                            text = "CH9329 (9600)",
                            filled = serialProtocol == SerialBridgeProtocol.CH9329 && serialBaud == 9600,
                            onClick = { onSelectSerialConfig(SerialBridgeProtocol.CH9329, 9600) }
                        )
                        TerminalActionButton(
                            text = "CH9329 (115200)",
                            filled = serialProtocol == SerialBridgeProtocol.CH9329 && serialBaud == 115200,
                            onClick = { onSelectSerialConfig(SerialBridgeProtocol.CH9329, 115200) }
                        )
                        TerminalActionButton(
                            text = "RP2040/ESP32 (115200)",
                            filled = serialProtocol == SerialBridgeProtocol.KEYOPS_CDC,
                            onClick = { onSelectSerialConfig(SerialBridgeProtocol.KEYOPS_CDC, 115200) }
                        )
                    }

                    TerminalActionButton(
                        text = "ESCANEAR ADAPTADOR USB-OTG",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onRefreshProbes
                    )

                    if (usbSerialDevices.isEmpty()) {
                        Text(
                            text = "> Enchufa el adaptador CH9329 o RP2040 por USB-OTG y se detectará automáticamente.",
                            color = p.textMuted,
                            fontSize = 10.sp
                        )
                    } else {
                        usbSerialDevices.forEach { dev ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(p.voidBlack)
                                    .border(1.dp, p.border, RoundedCornerShape(3.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${dev.productName} [${dev.chipHint}]",
                                        color = p.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "VID:0x%04X PID:0x%04X".format(dev.vendorId, dev.productId),
                                        color = p.textMuted,
                                        fontSize = 10.sp
                                    )
                                }
                                TerminalActionButton(
                                    text = "CONECTAR",
                                    filled = true,
                                    onClick = { onConnectUsbSerial(dev.deviceId) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bluetooth HID Panel
        if (activeTransport == TransportType.BLUETOOTH_HID) {
            TerminalBox(title = "BLUETOOTH HID (TECLADO + MOUSE)") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TerminalActionButton(
                            text = "VISIBLE 180s",
                            modifier = Modifier.weight(1f),
                            onClick = onMakeBtDiscoverable
                        )
                        TerminalActionButton(
                            text = "REFRESCAR HOSTS",
                            modifier = Modifier.weight(1f),
                            onClick = onRefreshProbes
                        )
                    }
                    if (bondedHosts.isEmpty()) {
                        Text(
                            text = "> Sin PCs emparejados. Haz visible el teléfono y empareja desde el PC.",
                            color = p.textMuted,
                            fontSize = 10.sp
                        )
                    } else {
                        bondedHosts.forEach { host ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(p.voidBlack)
                                    .border(1.dp, if (host.isConnected) p.success else p.border, RoundedCornerShape(3.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = host.name,
                                        color = p.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = host.address,
                                        color = p.textMuted,
                                        fontSize = 10.sp
                                    )
                                }
                                TerminalActionButton(
                                    text = if (host.isConnected) "CONECTADO" else "CONECTAR",
                                    filled = host.isConnected,
                                    onClick = { onConnectBtHost(host.address) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Target Keyboard Layout & Timing
        TerminalBox(title = "KEYMAP DEL PC & VELOCIDAD") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KeyboardLayout.entries.forEach { layout ->
                        TerminalActionButton(
                            text = "${layout.code} · ${layout.displayName}",
                            filled = keyboardLayout == layout,
                            onClick = { onSelectLayout(layout) }
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SpeedProfile.entries.forEach { sp ->
                        TerminalActionButton(
                            text = sp.label,
                            filled = speedProfile == sp,
                            onClick = { onSelectSpeed(sp) }
                        )
                    }
                }
            }
        }
    }
}
