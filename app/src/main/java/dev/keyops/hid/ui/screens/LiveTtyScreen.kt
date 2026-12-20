package dev.keyops.hid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keyops.hid.model.LogSeverity
import dev.keyops.hid.model.TerminalLogEntry
import dev.keyops.hid.ui.components.FullHardwareKeypad
import dev.keyops.hid.ui.components.TerminalActionButton
import dev.keyops.hid.ui.components.TerminalBox
import dev.keyops.hid.ui.theme.LocalTerminalPalette

@Composable
fun LiveTtyScreen(
    quickInput: String,
    logs: List<TerminalLogEntry>,
    onQuickInputChange: (String) -> Unit,
    onSendLine: (appendEnter: Boolean) -> Unit,
    onSendCombo: (label: String, mod: Int, keyCode: Int) -> Unit
) {
    val p = LocalTerminalPalette.current
    val listState = rememberLazyListState()

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TerminalBox(title = "INYECCIÓN DIRECTA TTY", accentBorder = true) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(p.voidBlack)
                    .border(1.dp, p.borderBright, RoundedCornerShape(3.dp))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "root@pc:~#",
                    color = p.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Spacer(Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (quickInput.isEmpty()) {
                        Text(
                            text = "Escribe comando en vivo para el PC...",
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
                            fontSize = 12.sp
                        ),
                        cursorBrush = SolidColor(p.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onSendLine(true) }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TerminalActionButton(
                    text = "ENVIAR + ENTER ↵",
                    filled = true,
                    enabled = quickInput.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    onClick = { onSendLine(true) }
                )
                TerminalActionButton(
                    text = "SOLO ESCRIBIR",
                    enabled = quickInput.isNotBlank(),
                    onClick = { onSendLine(false) }
                )
            }
        }

        TerminalBox(title = "TECLADO DE EMERGENCIA / HARDWARE") {
            FullHardwareKeypad(onKeyPress = onSendCombo)
        }

        TerminalBox(
            title = "MONITOR DE TRANSMISIÓN EN VIVO",
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(3.dp))
                    .background(p.voidBlack)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                items(logs.takeLast(80), key = { it.id }) { entry ->
                    val color = when (entry.severity) {
                        LogSeverity.TX -> p.accent
                        LogSeverity.SUCCESS -> p.success
                        LogSeverity.WARN -> p.warning
                        LogSeverity.ERROR -> p.danger
                        LogSeverity.INFO -> p.textMuted
                    }
                    Text(
                        text = "[${entry.timestamp.take(8)}] <${entry.source}> ${entry.message}" +
                            (entry.hexFrame?.let { " | HID[$it]" } ?: ""),
                        color = color,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 13.sp
                    )
                }
            }
        }
    }
}
