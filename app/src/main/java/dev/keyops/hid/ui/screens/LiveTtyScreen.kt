package dev.keyops.hid.ui.screens

import android.content.ClipboardManager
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keyops.hid.model.LogSeverity
import dev.keyops.hid.model.ScriptEntry
import dev.keyops.hid.model.TerminalLogEntry
import dev.keyops.hid.ui.HackerKeyLayer
import dev.keyops.hid.ui.components.HackerKeyboard
import dev.keyops.hid.ui.theme.LocalTerminalPalette

/**
 * Clean, distraction-free Terminal + Hacker Keyboard + Touchpad Mouse workspace.
 */
@Composable
fun LiveTtyScreen(
    quickInput: String,
    liveEchoBuffer: String,
    logs: List<TerminalLogEntry>,
    scripts: List<ScriptEntry>,
    keyboardLayer: HackerKeyLayer,
    latchedModifiers: Int,
    isCompactLandscape: Boolean,
    onQuickInputChange: (String) -> Unit,
    onSendLine: (appendEnter: Boolean) -> Unit,
    onInjectClipboard: (String) -> Unit,
    onSelectLayer: (HackerKeyLayer) -> Unit,
    onToggleModifier: (Int) -> Unit,
    onVirtualCharPress: (Char) -> Unit,
    onVirtualKeyPress: (String, Int) -> Unit,
    onSendCombo: (label: String, mod: Int, keyCode: Int) -> Unit,
    onMouseMove: (dx: Int, dy: Int, wheel: Int) -> Unit,
    onMouseClick: (buttonMask: Int) -> Unit,
    onInjectScript: (ScriptEntry) -> Unit,
    onOpenAllCommands: () -> Unit
) {
    val p = LocalTerminalPalette.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val pulse = rememberInfiniteTransition(label = "ttyCursor")
    val cursorAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "ttyCursorAlpha"
    )

    val quickMacros = remember(scripts) {
        val favs = scripts.filter { it.favorite }
        val rest = scripts.filterNot { it.favorite }
        (favs + rest).take(14)
    }

    LaunchedEffect(logs.size, liveEchoBuffer) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.voidBlack)
    ) {
        // 1. Clean Terminal Viewport (pure black, white text)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (isCompactLandscape) 4.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items(logs.takeLast(80), key = { it.id }) { entry ->
                val textColor = when (entry.severity) {
                    LogSeverity.ERROR -> p.danger
                    LogSeverity.WARN -> p.warning
                    LogSeverity.INFO -> p.textMuted
                    LogSeverity.TX, LogSeverity.SUCCESS -> p.textPrimary
                }
                Text(
                    text = entry.message,
                    color = textColor,
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (isCompactLandscape) 11.sp else 12.sp,
                    lineHeight = if (isCompactLandscape) 14.sp else 16.sp
                )
            }

            item(key = "live_echo") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = "ghostkey@pc:~$ ",
                        color = p.accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactLandscape) 11.sp else 12.sp
                    )
                    Text(
                        text = liveEchoBuffer,
                        color = p.textPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = if (isCompactLandscape) 11.sp else 12.sp
                    )
                    Box(
                        modifier = Modifier
                            .width(7.dp)
                            .height(13.dp)
                            .alpha(cursorAlpha)
                            .background(p.textPrimary)
                    )
                }
            }
        }

        // 2. Slim Command Prompt Line + 1-Tap Clipboard-to-PC Injector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.panelBg)
                .border(0.75.dp, p.border)
                .padding(horizontal = 8.dp, vertical = if (isCompactLandscape) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "$",
                color = p.accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Box(modifier = Modifier.weight(1f)) {
                if (quickInput.isEmpty()) {
                    Text(
                        text = "escribir comando o pegar con CLIP...",
                        color = p.textMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(p.voidBlack)
                    .border(1.dp, p.border, RoundedCornerShape(3.dp))
                    .clickable {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        val text = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        onInjectClipboard(text)
                    }
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "CLIP",
                    color = p.textPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
            if (quickInput.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(p.accent)
                        .clickable { onSendLine(true) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "↵",
                        color = p.voidBlack,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // 3. Single-Row Quick Macros Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.voidBlack)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = if (isCompactLandscape) 3.dp else 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(p.surfaceElevated)
                    .border(1.dp, p.accent.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                    .clickable(onClick = onOpenAllCommands)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "≡ TODOS",
                    color = p.textPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }

            quickMacros.forEach { script ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(p.panelBg)
                        .border(1.dp, p.border, RoundedCornerShape(3.dp))
                        .clickable { onInjectScript(script) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${script.category.code}: ${script.name.take(20)}",
                        color = p.textPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }
        }

        // 4. Authentic Hacker On-Screen Keyboard + Mouse Touchpad
        HackerKeyboard(
            layer = keyboardLayer,
            latchedModifiers = latchedModifiers,
            scripts = scripts,
            compactHeight = isCompactLandscape,
            onSelectLayer = onSelectLayer,
            onToggleModifier = onToggleModifier,
            onCharPress = onVirtualCharPress,
            onKeyPress = onVirtualKeyPress,
            onComboPress = onSendCombo,
            onMouseMove = onMouseMove,
            onMouseClick = onMouseClick,
            onInjectScript = onInjectScript
        )
    }
}
