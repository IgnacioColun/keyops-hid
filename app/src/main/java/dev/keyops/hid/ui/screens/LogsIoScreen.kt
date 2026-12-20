package dev.keyops.hid.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.keyops.hid.model.LogSeverity
import dev.keyops.hid.model.TerminalLogEntry
import dev.keyops.hid.ui.components.TerminalActionButton
import dev.keyops.hid.ui.components.TerminalBox
import dev.keyops.hid.ui.theme.LocalTerminalPalette

@Composable
fun LogsIoScreen(
    logs: List<TerminalLogEntry>,
    hexTraceEnabled: Boolean,
    onToggleHexTrace: (Boolean) -> Unit,
    onClearLogs: () -> Unit,
    onExportJson: () -> String,
    onImportPayload: (rawText: String, fallbackName: String) -> Int,
    onResetDefaults: () -> Unit
) {
    val p = LocalTerminalPalette.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var showImportDialog by remember { mutableStateOf(false) }
    var ioBanner by remember { mutableStateOf<String?>(null) }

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
        TerminalBox(title = "RESPADO / IMPORTAR SCRIPTS") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TerminalActionButton(
                        text = "EXPORTAR JSON",
                        filled = true,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val json = onExportJson()
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("keyops_backup.json", json))
                            ioBanner = "Backup JSON copiado al portapapeles (${json.length} bytes)"
                        }
                    )
                    TerminalActionButton(
                        text = "IMPORTAR",
                        modifier = Modifier.weight(1f),
                        onClick = { showImportDialog = true }
                    )
                    TerminalActionButton(
                        text = "RESET BASE",
                        color = p.warning,
                        onClick = {
                            onResetDefaults()
                            ioBanner = "Comandos base restaurados"
                        }
                    )
                }
                ioBanner?.let {
                    Text(text = "> $it", color = p.success, fontSize = 10.sp)
                }
            }
        }

        TerminalBox(
            title = "CONSOLA HEX / TELEMETRÍA (${logs.size})",
            accentBorder = true,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TerminalActionButton(
                    text = if (hexTraceEnabled) "HEX: ON" else "HEX: OFF",
                    filled = hexTraceEnabled,
                    onClick = { onToggleHexTrace(!hexTraceEnabled) }
                )
                TerminalActionButton(
                    text = "COPIAR LOGS",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val dump = logs.joinToString("\n") {
                            "[${it.timestamp}] [${it.source}] ${it.message}" +
                                (it.hexFrame?.let { h -> " [$h]" } ?: "")
                        }
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("keyops_logs.txt", dump))
                        ioBanner = "Consola copiada al portapapeles"
                    }
                )
                TerminalActionButton(
                    text = "LIMPIAR",
                    color = p.danger,
                    onClick = onClearLogs
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(3.dp))
                    .background(p.voidBlack)
                    .border(1.dp, p.border, RoundedCornerShape(3.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(logs, key = { it.id }) { entry ->
                    val color = when (entry.severity) {
                        LogSeverity.TX -> p.textPrimary
                        LogSeverity.SUCCESS -> p.textPrimary
                        LogSeverity.WARN -> p.warning
                        LogSeverity.ERROR -> p.danger
                        LogSeverity.INFO -> p.textMuted
                    }
                    Column {
                        Text(
                            text = "[${entry.timestamp}] <${entry.source}> ${entry.message}",
                            color = color,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            lineHeight = 13.sp
                        )
                        entry.hexFrame?.let { hex ->
                            Text(
                                text = "   └─ HID[8B]: $hex",
                                color = p.accentDim,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        var nameInput by remember { mutableStateOf("Payload Importado") }
        var rawInput by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showImportDialog = false }) {
            TerminalBox(title = "IMPORTAR JSON O DUCKYSCRIPT", accentBorder = true) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Nombre (si es DuckyScript/Texto)") },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accent,
                            unfocusedBorderColor = p.border,
                            focusedTextColor = p.textPrimary,
                            unfocusedTextColor = p.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rawInput,
                        onValueChange = { rawInput = it },
                        label = { Text("Pega JSON de KeyOps o DuckyScript") },
                        minLines = 5,
                        maxLines = 9,
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accent,
                            unfocusedBorderColor = p.border,
                            focusedTextColor = p.textPrimary,
                            unfocusedTextColor = p.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TerminalActionButton(
                            text = "CANCELAR",
                            color = p.textMuted,
                            onClick = { showImportDialog = false }
                        )
                        TerminalActionButton(
                            text = "IMPORTAR",
                            filled = true,
                            modifier = Modifier.weight(1f),
                            enabled = rawInput.isNotBlank(),
                            onClick = {
                                val count = onImportPayload(rawInput, nameInput)
                                ioBanner = if (count > 0) "Importados $count scripts" else "Formato no válido"
                                showImportDialog = false
                            }
                        )
                    }
                }
            }
        }
    }
}
