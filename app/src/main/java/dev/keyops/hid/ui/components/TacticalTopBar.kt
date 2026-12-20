package dev.keyops.hid.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keyops.hid.hid.TransportSnapshot
import dev.keyops.hid.model.ConnectionStatus
import dev.keyops.hid.model.InjectionProgress
import dev.keyops.hid.model.KeyboardLayout
import dev.keyops.hid.model.TransportType
import dev.keyops.hid.ui.TerminalTab
import dev.keyops.hid.ui.theme.LocalTerminalPalette

@Composable
fun TacticalTopBar(
    activeTab: TerminalTab,
    snapshot: TransportSnapshot,
    layout: KeyboardLayout,
    progress: InjectionProgress,
    compact: Boolean,
    onSelectTab: (TerminalTab) -> Unit,
    onToggleSimQuick: () -> Unit,
    onCycleLayout: () -> Unit,
    onCycleTheme: () -> Unit,
    onAbort: () -> Unit
) {
    val p = LocalTerminalPalette.current
    val pulse = rememberInfiniteTransition(label = "statusPulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "dotAlpha"
    )

    val statusColor = when (snapshot.status) {
        ConnectionStatus.CONNECTED -> p.success
        ConnectionStatus.ADVERTISING, ConnectionStatus.CONNECTING, ConnectionStatus.INITIALIZING -> p.warning
        ConnectionStatus.ERROR -> p.danger
        ConnectionStatus.DISCONNECTED -> p.textMuted
    }

    val linkText = when (snapshot.type) {
        TransportType.SIMULATOR -> "SIM"
        TransportType.BLUETOOTH_HID -> if (snapshot.status == ConnectionStatus.CONNECTED) "BT:ON" else "BT:OFF"
        TransportType.USB_GADGET -> if (snapshot.status == ConnectionStatus.CONNECTED) "USB:ON" else "USB"
        TransportType.USB_SERIAL_BRIDGE -> if (snapshot.status == ConnectionStatus.CONNECTED) "OTG:ON" else "OTG"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.panelBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Identity + Connection status
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onSelectTab(TerminalTab.LINK) }
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(dotAlpha)
                        .background(statusColor, CircleShape)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "ghostkey",
                    color = p.textPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Spacer(Modifier.width(6.dp))
                TopChip(
                    text = linkText,
                    textColor = if (snapshot.status == ConnectionStatus.CONNECTED) p.success else p.textPrimary,
                    borderColor = statusColor.copy(alpha = 0.7f),
                    onClick = { onSelectTab(TerminalTab.LINK) }
                )
            }

            // Right: Clean minimal navigation + keymap + quick SIM toggle
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopChip(
                    text = if (snapshot.type == TransportType.SIMULATOR) "SALIR SIM" else "SIM",
                    textColor = if (snapshot.type == TransportType.SIMULATOR) p.accent else p.textMuted,
                    borderColor = if (snapshot.type == TransportType.SIMULATOR) p.accent else p.border,
                    onClick = onToggleSimQuick
                )
                TopChip(
                    text = layout.code,
                    textColor = p.textPrimary,
                    borderColor = p.border,
                    onClick = onCycleLayout
                )
                TerminalTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    TopChip(
                        text = tab.code,
                        textColor = if (selected) p.voidBlack else p.textPrimary,
                        bgColor = if (selected) p.accent else p.voidBlack,
                        borderColor = if (selected) p.accent else p.border,
                        onClick = { onSelectTab(tab) }
                    )
                }
                TopChip(
                    text = "●",
                    textColor = p.accent,
                    borderColor = p.border,
                    onClick = onCycleTheme
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(p.border)
        )

        AnimatedVisibility(visible = progress.isInjecting) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.surfaceElevated)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "TX [${progress.currentStep}/${progress.totalSteps}] ${progress.currentPreview.take(28)}",
                        color = p.textPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(p.danger)
                            .clickable(onClick = onAbort)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "STOP",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = p.accent,
                    trackColor = p.border
                )
            }
        }
    }
}

@Composable
private fun TopChip(
    text: String,
    textColor: Color,
    borderColor: Color,
    bgColor: Color? = null,
    onClick: () -> Unit
) {
    val p = LocalTerminalPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(bgColor ?: p.voidBlack)
            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}
