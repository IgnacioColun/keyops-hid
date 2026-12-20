package dev.keyops.hid.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.keyops.hid.model.ExecutionMode
import dev.keyops.hid.model.ScriptCategory
import dev.keyops.hid.model.ScriptEntry
import dev.keyops.hid.model.TargetOs
import dev.keyops.hid.ui.theme.LocalTerminalPalette

@Composable
fun TerminalBox(
    modifier: Modifier = Modifier,
    title: String? = null,
    accentBorder: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalTerminalPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(p.panelBg)
            .border(
                width = 1.dp,
                color = if (accentBorder) p.borderBright else p.border,
                shape = RoundedCornerShape(4.dp)
            )
            .padding(10.dp)
    ) {
        if (title != null) {
            Text(
                text = "┌─[ $title ]",
                color = p.accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(6.dp))
        }
        content()
    }
}

@Composable
fun TerminalActionButton(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    color: Color? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val p = LocalTerminalPalette.current
    val resolved = color ?: p.accent
    val bg = when {
        !enabled -> p.voidBlack
        filled -> resolved
        else -> p.voidBlack
    }
    val fg = when {
        !enabled -> p.textMuted
        filled -> p.voidBlack
        else -> resolved
    }
    val borderColor = if (enabled) resolved.copy(alpha = 0.8f) else p.border

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
fun TerminalTag(
    text: String,
    color: Color? = null
) {
    val p = LocalTerminalPalette.current
    val c = color ?: p.accentDim
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(c.copy(alpha = 0.14f))
            .border(0.75.dp, c.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = c,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.sp,
            maxLines = 1
        )
    }
}

@Composable
fun ScriptEditorDialog(
    initial: ScriptEntry?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        category: ScriptCategory,
        targetOs: TargetOs,
        mode: ExecutionMode,
        payload: String,
        description: String,
        requiresAdminHint: Boolean
    ) -> Unit
) {
    val p = LocalTerminalPalette.current
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var category by remember(initial) { mutableStateOf(initial?.category ?: ScriptCategory.CUSTOM) }
    var targetOs by remember(initial) { mutableStateOf(initial?.targetOs ?: TargetOs.WINDOWS) }
    var mode by remember(initial) { mutableStateOf(initial?.mode ?: ExecutionMode.SHELL_COMMAND) }
    var payload by remember(initial) { mutableStateOf(initial?.payload ?: "") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var requiresAdmin by remember(initial) { mutableStateOf(initial?.requiresAdminHint ?: false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = p.accent,
        unfocusedBorderColor = p.border,
        focusedTextColor = p.textPrimary,
        unfocusedTextColor = p.textPrimary,
        cursorColor = p.accent,
        focusedLabelColor = p.accent,
        unfocusedLabelColor = p.textMuted
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TerminalBox(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 12.dp),
            title = if (initial == null) "NEW_PAYLOAD.SH" else "EDIT_PAYLOAD.SH",
            accentBorder = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del Script / Comando", fontFamily = FontFamily.Monospace) },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("MODO DE EJECUCIÓN:", color = p.textMuted, fontSize = 10.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExecutionMode.entries.forEach { m ->
                        TerminalActionButton(
                            text = "[${m.code}] ${m.label}",
                            filled = mode == m,
                            onClick = { mode = m }
                        )
                    }
                }

                Text("SISTEMA OBJETIVO:", color = p.textMuted, fontSize = 10.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TargetOs.entries.forEach { os ->
                        TerminalActionButton(
                            text = os.badge,
                            filled = targetOs == os,
                            onClick = { targetOs = os }
                        )
                    }
                }

                Text("CATEGORÍA:", color = p.textMuted, fontSize = 10.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScriptCategory.entries.forEach { cat ->
                        TerminalActionButton(
                            text = cat.code,
                            filled = category == cat,
                            onClick = { category = cat }
                        )
                    }
                }

                if (mode == ExecutionMode.MACRO_SCRIPT) {
                    Text("PLANTILLAS RÁPIDAS DUCKYSCRIPT:", color = p.textMuted, fontSize = 10.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val snippets = listOf(
                            "SHIFT F10",
                            "GUI r",
                            "DELAY 500",
                            "STRINGLN ",
                            "CTRL+SHIFT+ENTER",
                            "CTRL+ALT+DELETE",
                            "REPEAT 5"
                        )
                        snippets.forEach { snippet ->
                            TerminalActionButton(
                                text = "+$snippet",
                                onClick = {
                                    payload = if (payload.isBlank()) snippet else "$payload\n$snippet"
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = payload,
                    onValueChange = { payload = it },
                    label = {
                        Text(
                            when (mode) {
                                ExecutionMode.SHELL_COMMAND -> "Comandos (1 línea = comando + Enter)"
                                ExecutionMode.MACRO_SCRIPT -> "Macro (SHIFT F10, DELAY 500, STRINGLN ...)"
                                ExecutionMode.RAW_TEXT -> "Texto literal exacto"
                            },
                            fontFamily = FontFamily.Monospace
                        )
                    },
                    minLines = 4,
                    maxLines = 8,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción técnica / Notas de uso", fontFamily = FontFamily.Monospace) },
                    minLines = 2,
                    maxLines = 3,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { requiresAdmin = !requiresAdmin }
                ) {
                    Checkbox(
                        checked = requiresAdmin,
                        onCheckedChange = { requiresAdmin = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = p.accent,
                            uncheckedColor = p.borderBright,
                            checkmarkColor = p.voidBlack
                        )
                    )
                    Text(
                        text = "Requiere consola Admin / Elevada (badge [ADMIN])",
                        color = p.textPrimary,
                        fontSize = 11.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TerminalActionButton(text = "[CANCELAR]", color = p.textMuted, onClick = onDismiss)
                    Spacer(Modifier.width(8.dp))
                    TerminalActionButton(
                        text = "[GUARDAR]",
                        filled = true,
                        enabled = payload.isNotBlank(),
                        onClick = {
                            onSave(
                                initial?.id,
                                name,
                                category,
                                targetOs,
                                mode,
                                payload,
                                description,
                                requiresAdmin
                            )
                        }
                    )
                }
            }
        }
    }
}
