package dev.keyops.hid.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keyops.hid.hid.HidKeyCodes
import dev.keyops.hid.model.ScriptCategory
import dev.keyops.hid.model.ScriptEntry
import dev.keyops.hid.ui.HackerKeyLayer
import dev.keyops.hid.ui.theme.LocalTerminalPalette
import kotlin.math.roundToInt

/**
 * Tactile Hacker On-Screen Keyboard with sticky hardware modifiers (CTRL, ALT, SHIFT, WIN, ALTGR),
 * QWERTY + terminal symbols, F1-F12 / navigation layer, and 1-tap macro deck.
 */
@Composable
fun HackerKeyboard(
    layer: HackerKeyLayer,
    latchedModifiers: Int,
    scripts: List<ScriptEntry>,
    compactHeight: Boolean,
    onSelectLayer: (HackerKeyLayer) -> Unit,
    onToggleModifier: (Int) -> Unit,
    onCharPress: (Char) -> Unit,
    onKeyPress: (label: String, keyCode: Int) -> Unit,
    onComboPress: (label: String, modMask: Int, keyCode: Int) -> Unit,
    onMouseMove: (dx: Int, dy: Int, wheel: Int) -> Unit,
    onMouseClick: (buttonMask: Int) -> Unit,
    onInjectScript: (ScriptEntry) -> Unit
) {
    val p = LocalTerminalPalette.current
    val keyH = if (compactHeight) 30.dp else 40.dp
    val shiftOn = (latchedModifiers and HidKeyCodes.MOD_LSHIFT) != 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.panelBg)
            .border(1.dp, p.border)
            .padding(horizontal = 4.dp, vertical = if (compactHeight) 3.dp else 5.dp),
        verticalArrangement = Arrangement.spacedBy(if (compactHeight) 3.dp else 4.dp)
    ) {
        // Modifier + Layer bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModifierKeyCap(
                label = "CTRL",
                active = (latchedModifiers and HidKeyCodes.MOD_LCTRL) != 0,
                height = if (compactHeight) 25.dp else 29.dp,
                onClick = { onToggleModifier(HidKeyCodes.MOD_LCTRL) }
            )
            ModifierKeyCap(
                label = "ALT",
                active = (latchedModifiers and HidKeyCodes.MOD_LALT) != 0,
                height = if (compactHeight) 25.dp else 29.dp,
                onClick = { onToggleModifier(HidKeyCodes.MOD_LALT) }
            )
            ModifierKeyCap(
                label = "SHIFT",
                active = shiftOn,
                height = if (compactHeight) 25.dp else 29.dp,
                onClick = { onToggleModifier(HidKeyCodes.MOD_LSHIFT) }
            )
            ModifierKeyCap(
                label = "WIN",
                active = (latchedModifiers and HidKeyCodes.MOD_LGUI) != 0,
                height = if (compactHeight) 25.dp else 29.dp,
                onClick = { onToggleModifier(HidKeyCodes.MOD_LGUI) }
            )
            ModifierKeyCap(
                label = "ALTGR",
                active = (latchedModifiers and HidKeyCodes.MOD_RALT) != 0,
                height = if (compactHeight) 25.dp else 29.dp,
                onClick = { onToggleModifier(HidKeyCodes.MOD_RALT) }
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .width(1.dp)
                    .height(18.dp)
                    .background(p.border)
            )

            HackerKeyLayer.entries.forEach { targetLayer ->
                val selected = targetLayer == layer
                Box(
                    modifier = Modifier
                        .height(if (compactHeight) 25.dp else 29.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (selected) p.textPrimary else p.voidBlack)
                        .border(1.dp, if (selected) p.textPrimary else p.border, RoundedCornerShape(3.dp))
                        .clickable { onSelectLayer(targetLayer) }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = targetLayer.label,
                        color = if (selected) p.voidBlack else p.textPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }
        }

        when (layer) {
            HackerKeyLayer.QWERTY -> QwertyLayer(
                shiftOn = shiftOn,
                keyHeight = keyH,
                onToggleShift = { onToggleModifier(HidKeyCodes.MOD_LSHIFT) },
                onCharPress = onCharPress,
                onKeyPress = onKeyPress
            )

            HackerKeyLayer.SYMBOLS -> SymbolsLayer(
                keyHeight = keyH,
                onCharPress = onCharPress,
                onKeyPress = onKeyPress,
                onBackToQwerty = { onSelectLayer(HackerKeyLayer.QWERTY) }
            )

            HackerKeyLayer.FN_NAV -> FnNavLayer(
                keyHeight = keyH,
                onKeyPress = onKeyPress,
                onComboPress = onComboPress
            )

            HackerKeyLayer.MOUSE -> MouseTouchpadLayer(
                compactHeight = compactHeight,
                onMouseMove = onMouseMove,
                onMouseClick = onMouseClick
            )

            HackerKeyLayer.MACROS -> MacrosPadLayer(
                scripts = scripts,
                compactHeight = compactHeight,
                onInjectScript = onInjectScript
            )
        }
    }
}

@Composable
private fun QwertyLayer(
    shiftOn: Boolean,
    keyHeight: Dp,
    onToggleShift: () -> Unit,
    onCharPress: (Char) -> Unit,
    onKeyPress: (String, Int) -> Unit
) {
    val digits = listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '0')
    val rowQ = listOf('q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p')
    val rowA = listOf('a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l', '-')
    val rowZ = listOf('z', 'x', 'c', 'v', 'b', 'n', 'm')

    // Row 1: Digits
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        digits.forEach { d ->
            KeyCap(
                label = d.toString(),
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = { onCharPress(d) }
            )
        }
    }

    // Row 2: Q..P
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        rowQ.forEach { ch ->
            val shown = if (shiftOn) ch.uppercaseChar() else ch
            KeyCap(
                label = shown.toString(),
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = { onCharPress(ch) }
            )
        }
    }

    // Row 3: A..L + -
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        rowA.forEach { ch ->
            val shown = if (shiftOn && ch.isLetter()) ch.uppercaseChar() else ch
            KeyCap(
                label = shown.toString(),
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = { onCharPress(ch) }
            )
        }
    }

    // Row 4: SHIFT + Z..M + \ + BKSP
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        KeyCap(
            label = "⇧",
            height = keyHeight,
            isSpecial = true,
            isHighlighted = shiftOn,
            modifier = Modifier.weight(1.3f),
            onClick = onToggleShift
        )
        rowZ.forEach { ch ->
            val shown = if (shiftOn) ch.uppercaseChar() else ch
            KeyCap(
                label = shown.toString(),
                height = keyHeight,
                modifier = Modifier.weight(1f),
                onClick = { onCharPress(ch) }
            )
        }
        KeyCap(
            label = "\\",
            height = keyHeight,
            modifier = Modifier.weight(0.95f),
            onClick = { onCharPress('\\') }
        )
        KeyCap(
            label = "⌫",
            height = keyHeight,
            isSpecial = true,
            modifier = Modifier.weight(1.35f),
            onClick = { onKeyPress("BKSP", HidKeyCodes.KEY_BACKSPACE) }
        )
    }

    // Row 5: ESC + TAB + / + SPACE + . + ARROWS + ENTER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        KeyCap(
            label = "ESC",
            height = keyHeight,
            isSpecial = true,
            modifier = Modifier.weight(1.05f),
            onClick = { onKeyPress("ESC", HidKeyCodes.KEY_ESC) }
        )
        KeyCap(
            label = "TAB",
            height = keyHeight,
            isSpecial = true,
            modifier = Modifier.weight(1.05f),
            onClick = { onKeyPress("TAB", HidKeyCodes.KEY_TAB) }
        )
        KeyCap(
            label = "/",
            height = keyHeight,
            modifier = Modifier.weight(0.85f),
            onClick = { onCharPress('/') }
        )
        KeyCap(
            label = "SPACE",
            height = keyHeight,
            modifier = Modifier.weight(2.6f),
            onClick = { onKeyPress("SPACE", HidKeyCodes.KEY_SPACE) }
        )
        KeyCap(
            label = ".",
            height = keyHeight,
            modifier = Modifier.weight(0.8f),
            onClick = { onCharPress('.') }
        )
        KeyCap(
            label = "◄",
            height = keyHeight,
            isSpecial = true,
            modifier = Modifier.weight(0.85f),
            onClick = { onKeyPress("LEFT", HidKeyCodes.KEY_LEFT) }
        )
        KeyCap(
            label = "▲",
            height = keyHeight,
            isSpecial = true,
            modifier = Modifier.weight(0.85f),
            onClick = { onKeyPress("UP", HidKeyCodes.KEY_UP) }
        )
        KeyCap(
            label = "▼",
            height = keyHeight,
            isSpecial = true,
            modifier = Modifier.weight(0.85f),
            onClick = { onKeyPress("DOWN", HidKeyCodes.KEY_DOWN) }
        )
        KeyCap(
            label = "►",
            height = keyHeight,
            isSpecial = true,
            modifier = Modifier.weight(0.85f),
            onClick = { onKeyPress("RIGHT", HidKeyCodes.KEY_RIGHT) }
        )
        KeyCap(
            label = "↵",
            height = keyHeight,
            isSpecial = true,
            isAccentBorder = true,
            modifier = Modifier.weight(1.35f),
            onClick = { onKeyPress("ENTER", HidKeyCodes.KEY_ENTER) }
        )
    }
}

@Composable
private fun SymbolsLayer(
    keyHeight: Dp,
    onCharPress: (Char) -> Unit,
    onKeyPress: (String, Int) -> Unit,
    onBackToQwerty: () -> Unit
) {
    val rows = listOf(
        listOf('!', '@', '#', '$', '%', '^', '&', '*', '(', ')'),
        listOf('-', '_', '=', '+', '[', ']', '{', '}', '\\', '|'),
        listOf(';', ':', '\'', '"', ',', '.', '<', '>', '/', '?')
    )
    rows.forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            row.forEach { ch ->
                KeyCap(
                    label = ch.toString(),
                    height = keyHeight,
                    modifier = Modifier.weight(1f),
                    onClick = { onCharPress(ch) }
                )
            }
        }
    }

    // Row 4: ` ~ + system nav
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        KeyCap(label = "`", height = keyHeight, modifier = Modifier.weight(1f), onClick = { onCharPress('`') })
        KeyCap(label = "~", height = keyHeight, modifier = Modifier.weight(1f), onClick = { onCharPress('~') })
        KeyCap(label = "HOME", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1.3f), onClick = { onKeyPress("HOME", HidKeyCodes.KEY_HOME) })
        KeyCap(label = "END", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1.3f), onClick = { onKeyPress("END", HidKeyCodes.KEY_END) })
        KeyCap(label = "PGUP", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1.3f), onClick = { onKeyPress("PGUP", HidKeyCodes.KEY_PAGE_UP) })
        KeyCap(label = "PGDN", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1.3f), onClick = { onKeyPress("PGDN", HidKeyCodes.KEY_PAGE_DOWN) })
        KeyCap(label = "DEL", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1.3f), onClick = { onKeyPress("DEL", HidKeyCodes.KEY_DELETE) })
        KeyCap(label = "⌫", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1.3f), onClick = { onKeyPress("BKSP", HidKeyCodes.KEY_BACKSPACE) })
    }

    // Row 5
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        KeyCap(label = "ABC", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1.4f), onClick = onBackToQwerty)
        KeyCap(label = "ESC", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1.1f), onClick = { onKeyPress("ESC", HidKeyCodes.KEY_ESC) })
        KeyCap(label = "TAB", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1.1f), onClick = { onKeyPress("TAB", HidKeyCodes.KEY_TAB) })
        KeyCap(label = "SPACE", height = keyHeight, modifier = Modifier.weight(3f), onClick = { onKeyPress("SPACE", HidKeyCodes.KEY_SPACE) })
        KeyCap(label = "INS", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1.1f), onClick = { onKeyPress("INS", HidKeyCodes.KEY_INSERT) })
        KeyCap(label = "PRTSC", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1.3f), onClick = { onKeyPress("PRTSC", HidKeyCodes.KEY_PRINTSCREEN) })
        KeyCap(label = "↵", height = keyHeight, isSpecial = true, isAccentBorder = true, modifier = Modifier.weight(1.4f), onClick = { onKeyPress("ENTER", HidKeyCodes.KEY_ENTER) })
    }
}

@Composable
private fun FnNavLayer(
    keyHeight: Dp,
    onKeyPress: (String, Int) -> Unit,
    onComboPress: (String, Int, Int) -> Unit
) {
    // F1..F6
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        (1..6).forEach { n ->
            KeyCap(
                label = "F$n",
                height = keyHeight,
                isSpecial = true,
                modifier = Modifier.weight(1f),
                onClick = { onKeyPress("F$n", HidKeyCodes.KEY_F1 + n - 1) }
            )
        }
    }
    // F7..F12
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        (7..12).forEach { n ->
            KeyCap(
                label = "F$n",
                height = keyHeight,
                isSpecial = true,
                modifier = Modifier.weight(1f),
                onClick = { onKeyPress("F$n", HidKeyCodes.KEY_F1 + n - 1) }
            )
        }
    }
    // Emergency Windows / BIOS / Linux Combos
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        KeyCap(
            label = "SHIFT+F10",
            height = keyHeight,
            isSpecial = true,
            isAccentBorder = true,
            modifier = Modifier.weight(1.2f),
            onClick = { onComboPress("SHIFT+F10", HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_F10) }
        )
        KeyCap(
            label = "WIN+R",
            height = keyHeight,
            isSpecial = true,
            isAccentBorder = true,
            modifier = Modifier.weight(1f),
            onClick = { onComboPress("WIN+R", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_R) }
        )
        KeyCap(
            label = "CTRL+ALT+DEL",
            height = keyHeight,
            isSpecial = true,
            isAccentBorder = true,
            modifier = Modifier.weight(1.4f),
            onClick = { onComboPress("CTRL+ALT+DEL", HidKeyCodes.MOD_LCTRL or HidKeyCodes.MOD_LALT, HidKeyCodes.KEY_DELETE) }
        )
        KeyCap(
            label = "TASKMGR",
            height = keyHeight,
            isSpecial = true,
            modifier = Modifier.weight(1.1f),
            onClick = { onComboPress("CTRL+SHIFT+ESC", HidKeyCodes.MOD_LCTRL or HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_ESC) }
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        KeyCap(label = "CTRL+C", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1f), onClick = { onComboPress("CTRL+C", HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_C) })
        KeyCap(label = "CTRL+D", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1f), onClick = { onComboPress("CTRL+D", HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_D) })
        KeyCap(label = "CTRL+Z", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1f), onClick = { onComboPress("CTRL+Z", HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_Z) })
        KeyCap(label = "ALT+TAB", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1f), onClick = { onComboPress("ALT+TAB", HidKeyCodes.MOD_LALT, HidKeyCodes.KEY_TAB) })
        KeyCap(label = "ALT+F4", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1f), onClick = { onComboPress("ALT+F4", HidKeyCodes.MOD_LALT, HidKeyCodes.KEY_F4) })
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        KeyCap(label = "ESC", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1f), onClick = { onKeyPress("ESC", HidKeyCodes.KEY_ESC) })
        KeyCap(label = "DEL", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1f), onClick = { onKeyPress("DEL", HidKeyCodes.KEY_DELETE) })
        KeyCap(label = "HOME", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1f), onClick = { onKeyPress("HOME", HidKeyCodes.KEY_HOME) })
        KeyCap(label = "END", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1f), onClick = { onKeyPress("END", HidKeyCodes.KEY_END) })
        KeyCap(label = "MENU", height = keyHeight, isSpecial = true, modifier = Modifier.weight(1f), onClick = { onKeyPress("MENU", HidKeyCodes.KEY_APPLICATION) })
        KeyCap(label = "↵", height = keyHeight, isSpecial = true, isAccentBorder = true, modifier = Modifier.weight(1f), onClick = { onKeyPress("ENTER", HidKeyCodes.KEY_ENTER) })
    }
}

@Composable
private fun MouseTouchpadLayer(
    compactHeight: Boolean,
    onMouseMove: (dx: Int, dy: Int, wheel: Int) -> Unit,
    onMouseClick: (buttonMask: Int) -> Unit
) {
    val p = LocalTerminalPalette.current
    val padHeight = if (compactHeight) 118.dp else 166.dp
    val btnHeight = if (compactHeight) 32.dp else 40.dp

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(padHeight)
                .clip(RoundedCornerShape(4.dp))
                .background(p.voidBlack)
                .border(1.dp, p.borderBright.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val dx = (dragAmount.x * 1.35f).roundToInt().coerceIn(-127, 127)
                        val dy = (dragAmount.y * 1.35f).roundToInt().coerceIn(-127, 127)
                        if (dx != 0 || dy != 0) {
                            onMouseMove(dx, dy, 0)
                        }
                    }
                }
                .clickable { onMouseClick(1) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "TOUCHPAD HID\nDesliza para mover · Toca para clic izq",
                color = p.textMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
        }

        Column(
            modifier = Modifier.width(56.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KeyCap(
                label = "SCR ▲",
                height = (padHeight - 4.dp) / 2,
                isSpecial = true,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onMouseMove(0, 0, 2) }
            )
            KeyCap(
                label = "SCR ▼",
                height = (padHeight - 4.dp) / 2,
                isSpecial = true,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onMouseMove(0, 0, -2) }
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        KeyCap(
            label = "CLIC IZQ",
            height = btnHeight,
            isSpecial = true,
            isAccentBorder = true,
            modifier = Modifier.weight(1.4f),
            onClick = { onMouseClick(1) }
        )
        KeyCap(
            label = "MED",
            height = btnHeight,
            isSpecial = true,
            modifier = Modifier.weight(0.7f),
            onClick = { onMouseClick(4) }
        )
        KeyCap(
            label = "CLIC DER",
            height = btnHeight,
            isSpecial = true,
            modifier = Modifier.weight(1.4f),
            onClick = { onMouseClick(2) }
        )
    }
}

@Composable
private fun MacrosPadLayer(
    scripts: List<ScriptEntry>,
    compactHeight: Boolean,
    onInjectScript: (ScriptEntry) -> Unit
) {
    val p = LocalTerminalPalette.current
    var categoryFilter by remember { mutableStateOf<ScriptCategory?>(null) }
    val filtered = remember(scripts, categoryFilter) {
        if (categoryFilter == null) scripts else scripts.filter { it.category == categoryFilter }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        MacroFilterChip("ALL", categoryFilter == null) { categoryFilter = null }
        ScriptCategory.entries.forEach { cat ->
            if (scripts.any { it.category == cat }) {
                MacroFilterChip(cat.code, categoryFilter == cat) {
                    categoryFilter = if (categoryFilter == cat) null else cat
                }
            }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (compactHeight) 3 else 2),
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compactHeight) 136.dp else 178.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(filtered, key = { it.id }) { script ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(p.keyCapBg)
                    .border(1.dp, p.border, RoundedCornerShape(4.dp))
                    .clickable { onInjectScript(script) }
                    .padding(horizontal = 8.dp, vertical = 7.dp)
            ) {
                Column {
                    Text(
                        text = script.name,
                        color = p.textPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "[${script.targetOs.badge}] ${script.payload.lineSequence().firstOrNull().orEmpty().take(28)}",
                        color = p.textMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MacroFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val p = LocalTerminalPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) p.accent else p.voidBlack)
            .border(1.dp, if (selected) p.accent else p.border, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = if (selected) p.voidBlack else p.textPrimary,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp
        )
    }
}

@Composable
private fun ModifierKeyCap(
    label: String,
    active: Boolean,
    height: Dp,
    onClick: () -> Unit
) {
    val p = LocalTerminalPalette.current
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) p.accent else p.keyCapSpecialBg)
            .border(1.dp, if (active) p.accent else p.border, RoundedCornerShape(4.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) p.voidBlack else p.textPrimary,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun KeyCap(
    label: String,
    height: Dp,
    modifier: Modifier = Modifier,
    isSpecial: Boolean = false,
    isHighlighted: Boolean = false,
    isAccentBorder: Boolean = false,
    onClick: () -> Unit
) {
    val p = LocalTerminalPalette.current
    val haptic = LocalHapticFeedback.current

    val bg = when {
        isHighlighted -> p.accent
        isSpecial -> p.keyCapSpecialBg
        else -> p.keyCapBg
    }
    val border = when {
        isHighlighted || isAccentBorder -> p.accent
        else -> p.border
    }
    val fg: Color = if (isHighlighted) p.voidBlack else p.textPrimary

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(4.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (isSpecial) FontWeight.Bold else FontWeight.Medium,
            fontSize = if (label.length > 4) 9.sp else if (label.length > 1) 10.sp else 13.sp,
            maxLines = 1
        )
    }
}
