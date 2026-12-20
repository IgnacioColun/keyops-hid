package dev.keyops.hid

import dev.keyops.hid.hid.HidAction
import dev.keyops.hid.hid.HidKeyCodes
import dev.keyops.hid.hid.ScriptParser
import dev.keyops.hid.model.ExecutionMode
import dev.keyops.hid.model.KeyboardLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScriptParserTest {

    @Test
    fun `compiles OOBE bypassnro macro with Shift+F10, delay, and StringLn`() {
        val macro = """
            REM Test OOBE
            SHIFT F10
            DELAY 900
            STRINGLN oobe\bypassnro
        """.trimIndent()

        val actions = ScriptParser.compilePayload(macro, ExecutionMode.MACRO_SCRIPT, KeyboardLayout.ES_LATAM)
        assertEquals(4, actions.size)

        val first = actions[0] as HidAction.KeyCombo
        assertEquals(HidKeyCodes.MOD_LSHIFT, first.stroke.modifierMask)
        assertEquals(HidKeyCodes.KEY_F10, first.stroke.keyCode)

        val delay = actions[1] as HidAction.Delay
        assertEquals(900L, delay.durationMs)

        val text = actions[2] as HidAction.TypeText
        assertEquals("oobe\\bypassnro", text.text)
        assertTrue(text.strokes.isNotEmpty())

        val enter = actions[3] as HidAction.KeyCombo
        assertEquals(HidKeyCodes.KEY_ENTER, enter.stroke.keyCode)
    }

    @Test
    fun `compiles multi-modifier key combos and REPEAT directive`() {
        val macro = """
            CTRL+ALT+DELETE
            GUI r
            F2
            REPEAT 3
        """.trimIndent()

        val actions = ScriptParser.compilePayload(macro, ExecutionMode.MACRO_SCRIPT, KeyboardLayout.EN_US)
        assertEquals(6, actions.size)

        val cad = actions[0] as HidAction.KeyCombo
        assertEquals(HidKeyCodes.MOD_LCTRL or HidKeyCodes.MOD_LALT, cad.stroke.modifierMask)
        assertEquals(HidKeyCodes.KEY_DELETE, cad.stroke.keyCode)

        val winR = actions[1] as HidAction.KeyCombo
        assertEquals(HidKeyCodes.MOD_LGUI, winR.stroke.modifierMask)
        assertEquals(HidKeyCodes.KEY_R, winR.stroke.keyCode)

        for (i in 2..5) {
            val f2 = actions[i] as HidAction.KeyCombo
            assertEquals(HidKeyCodes.KEY_F2, f2.stroke.keyCode)
        }
    }

    @Test
    fun `shell command mode appends Enter per non-empty line`() {
        val cmd = """
            ipconfig /flushdns
            ipconfig /renew
        """.trimIndent()

        val actions = ScriptParser.compilePayload(cmd, ExecutionMode.SHELL_COMMAND, KeyboardLayout.EN_US, lineDelayMs = 150L)
        assertEquals(5, actions.size)
        assertTrue(actions[0] is HidAction.TypeText)
        assertTrue(actions[1] is HidAction.KeyCombo)
        assertEquals(150L, (actions[2] as HidAction.Delay).durationMs)
        assertTrue(actions[3] is HidAction.TypeText)
        assertTrue(actions[4] is HidAction.KeyCombo)
    }
}
