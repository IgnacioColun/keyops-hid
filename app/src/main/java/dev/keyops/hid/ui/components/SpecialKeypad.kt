package dev.keyops.hid.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.keyops.hid.hid.HidKeyCodes
import dev.keyops.hid.ui.theme.LocalTerminalPalette

data class EmergencyKeyDef(
    val label: String,
    val mod: Int,
    val keyCode: Int,
    val isAlert: Boolean = false
)

object EmergencyKeys {
    val quickStrip = listOf(
        EmergencyKeyDef("ESC", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_ESC),
        EmergencyKeyDef("TAB", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_TAB),
        EmergencyKeyDef("ENTER", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_ENTER),
        EmergencyKeyDef("SHIFT+F10", HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_F10),
        EmergencyKeyDef("WIN+R", HidKeyCodes.MOD_LGUI, HidKeyCodes.KEY_R),
        EmergencyKeyDef("CTRL+ALT+DEL", HidKeyCodes.MOD_LCTRL or HidKeyCodes.MOD_LALT, HidKeyCodes.KEY_DELETE, true),
        EmergencyKeyDef("TASKMGR", HidKeyCodes.MOD_LCTRL or HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_ESC),
        EmergencyKeyDef("ALT+F4", HidKeyCodes.MOD_LALT, HidKeyCodes.KEY_F4, true),
        EmergencyKeyDef("ALT+TAB", HidKeyCodes.MOD_LALT, HidKeyCodes.KEY_TAB),
        EmergencyKeyDef("CTRL+C", HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_C, true),
        EmergencyKeyDef("CTRL+D", HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_D)
    )

    val functionRow = (1..12).map { n ->
        EmergencyKeyDef("F$n", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_F1 + (n - 1))
    }

    val navRow = listOf(
        EmergencyKeyDef("INS", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_INSERT),
        EmergencyKeyDef("HOME", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_HOME),
        EmergencyKeyDef("PGUP", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_PAGE_UP),
        EmergencyKeyDef("DEL", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_DELETE),
        EmergencyKeyDef("END", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_END),
        EmergencyKeyDef("PGDN", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_PAGE_DOWN),
        EmergencyKeyDef("PRTSC", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_PRINTSCREEN),
        EmergencyKeyDef("MENU", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_APPLICATION)
    )

    val arrowRow = listOf(
        EmergencyKeyDef("◄ LEFT", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_LEFT),
        EmergencyKeyDef("▲ UP", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_UP),
        EmergencyKeyDef("▼ DOWN", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_DOWN),
        EmergencyKeyDef("► RIGHT", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_RIGHT),
        EmergencyKeyDef("BKSP", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_BACKSPACE),
        EmergencyKeyDef("SPACE", HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_SPACE)
    )
}

@Composable
fun QuickEmergencyKeyStrip(
    onKeyPress: (label: String, mod: Int, keyCode: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalTerminalPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        EmergencyKeys.quickStrip.forEach { k ->
            TerminalActionButton(
                text = k.label,
                color = if (k.isAlert) p.warning else p.accent,
                onClick = { onKeyPress(k.label, k.mod, k.keyCode) }
            )
        }
    }
}

@Composable
fun FullHardwareKeypad(
    onKeyPress: (label: String, mod: Int, keyCode: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalTerminalPalette.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        QuickEmergencyKeyStrip(onKeyPress = onKeyPress)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            EmergencyKeys.functionRow.forEach { k ->
                TerminalActionButton(
                    text = k.label,
                    color = p.accentDim,
                    onClick = { onKeyPress(k.label, k.mod, k.keyCode) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            EmergencyKeys.navRow.forEach { k ->
                TerminalActionButton(
                    text = k.label,
                    color = p.textPrimary,
                    onClick = { onKeyPress(k.label, k.mod, k.keyCode) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            EmergencyKeys.arrowRow.forEach { k ->
                TerminalActionButton(
                    text = k.label,
                    color = p.accent,
                    onClick = { onKeyPress(k.label, k.mod, k.keyCode) }
                )
            }
        }
    }
}
