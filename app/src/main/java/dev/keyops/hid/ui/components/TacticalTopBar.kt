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
import dev.keyops.hid.model.TerminalThemeMode
import dev.keyops.hid.ui.theme.LocalTerminalPalette

@Composable
fun TacticalTopBar(
    snapshot: TransportSnapshot,
    layout: KeyboardLayout,
    themeMode: TerminalThemeMode,
    progress: InjectionProgress,
    compact: Boolean,
    onTransportClick: () -> Unit,
    onCycleLayout: () -> Unit,
    onCycleTheme: () -> Unit,
    onAbort: () -> Unit
) {
    val p = LocalTerminalPalette.current
    val pulse = rememberInfiniteTransition(label = "cursor")
    val cursorAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "cursorAlpha"
    )

    val statusColor = when (snapshot.status) {
        ConnectionStatus.CONNECTED -> p.success
        ConnectionStatus.ADVERTISING, ConnectionStatus.CONNECTING, ConnectionStatus.INITIALIZING -> p.warning
        ConnectionStatus.ERROR -> p.danger
        ConnectionStatus.DISCONNECTED -> p.textMuted
    }
    val statusShort = when (snapshot.status) {
        ConnectionStatus.CONNECTED -> "ONLINE"
        ConnectionStatus.ADVERTISING -> "WAIT"
        ConnectionStatus.CONNECTING -> "SYNC"
        ConnectionStatus.INITIALIZING -> "INIT"
        ConnectionStatus.ERROR -> "ERR"
        ConnectionStatus.DISCONNECTED -> "OFF"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.panelBg)
            .border(1.dp, p.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compact) 5.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(cursorAlpha)
                        .background(statusColor, RoundedCornerShape(1.dp))
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "root@keyops",
                    color = p.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 12.sp else 13.sp
                )
                Text(
                    text = ":~$",
                    color = p.textMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (compact) 12.sp else 13.sp
                )
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(13.dp)
                        .alpha(cursorAlpha)
                        .background(p.accent)
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HudPill(
                    text = "${snapshot.type.code}:$statusShort",
                    color = statusColor,
                    onClick = onTransportClick
                )
                HudPill(
                    text = layout.code,
                    color = p.accent,
                    onClick = onCycleLayout
                )
                if (snapshot.ledState.capsLock) {
                    HudPill(text = "CAPS", color = p.warning, onClick = {})
                }
                if (snapshot.ledState.numLock) {
                    HudPill(text = "NUM", color = p.accentDim, onClick = {})
                }
                HudPill(
                    text = themeMode.code,
                    color = p.textPrimary,
                    onClick = onCycleTheme
                )
            }
        }

        AnimatedVisibility(visible = progress.isInjecting) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.surfaceElevated)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "TX [${progress.currentStep}/${progress.totalSteps}] ${progress.currentPreview.take(30)}",
                        color = p.accent,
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
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "ABORTAR",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = p.accent,
                    trackColor = p.border
                )
            }
        }
    }
}

@Composable
fun HudPill(
    text: String,
    color: Color,
    onClick: () -> Unit
) {
    val p = LocalTerminalPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(p.voidBlack)
            .border(1.dp, color.copy(alpha = 0.65f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(
            text = "[$text]",
            color = color,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}
