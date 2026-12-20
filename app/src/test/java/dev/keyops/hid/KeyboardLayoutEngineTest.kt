package dev.keyops.hid

import dev.keyops.hid.hid.HidKeyCodes
import dev.keyops.hid.hid.KeyboardLayoutEngine
import dev.keyops.hid.model.KeyboardLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutEngineTest {

    @Test
    fun `en_us encodes powerShell and cmd symbols accurately`() {
        val backslash = KeyboardLayoutEngine.strokesForChar('\\', KeyboardLayout.EN_US)
        assertEquals(1, backslash.size)
        assertEquals(HidKeyCodes.KEY_BACKSLASH, backslash[0].keyCode)
        assertEquals(HidKeyCodes.MOD_NONE, backslash[0].modifierMask)

        val pipe = KeyboardLayoutEngine.strokesForChar('|', KeyboardLayout.EN_US)
        assertEquals(HidKeyCodes.MOD_LSHIFT, pipe[0].modifierMask)
        assertEquals(HidKeyCodes.KEY_BACKSLASH, pipe[0].keyCode)

        val dollar = KeyboardLayoutEngine.strokesForChar('$', KeyboardLayout.EN_US)
        assertEquals(HidKeyCodes.MOD_LSHIFT, dollar[0].modifierMask)
        assertEquals(HidKeyCodes.KEY_4, dollar[0].keyCode)
    }

    @Test
    fun `es_latam maps backslash to AltGr plus apostrophe and at-sign to AltGr plus Q`() {
        val backslash = KeyboardLayoutEngine.strokesForChar('\\', KeyboardLayout.ES_LATAM)
        assertEquals(1, backslash.size)
        assertEquals(HidKeyCodes.MOD_RALT, backslash[0].modifierMask)
        assertEquals(HidKeyCodes.KEY_MINUS, backslash[0].keyCode)

        val at = KeyboardLayoutEngine.strokesForChar('@', KeyboardLayout.ES_LATAM)
        assertEquals(1, at.size)
        assertEquals(HidKeyCodes.MOD_RALT, at[0].modifierMask)
        assertEquals(HidKeyCodes.KEY_Q, at[0].keyCode)

        val slash = KeyboardLayoutEngine.strokesForChar('/', KeyboardLayout.ES_LATAM)
        assertEquals(HidKeyCodes.MOD_LSHIFT, slash[0].modifierMask)
        assertEquals(HidKeyCodes.KEY_7, slash[0].keyCode)
    }

    @Test
    fun `es_es maps at-sign to AltGr plus 2 and dead caret followed by space`() {
        val at = KeyboardLayoutEngine.strokesForChar('@', KeyboardLayout.ES_ES)
        assertEquals(1, at.size)
        assertEquals(HidKeyCodes.MOD_RALT, at[0].modifierMask)
        assertEquals(HidKeyCodes.KEY_2, at[0].keyCode)

        val caret = KeyboardLayoutEngine.strokesForChar('^', KeyboardLayout.ES_ES)
        assertEquals(2, caret.size)
        assertEquals(HidKeyCodes.KEY_SPACE, caret[1].keyCode)
    }

    @Test
    fun `all supported ASCII shell characters resolve on every layout`() {
        val sample = "abcXYZ019 !@#\$%^&*()-_=+[]{};:'\",.<>/?\\|`~\n\t"
        KeyboardLayout.entries.forEach { layout ->
            for (ch in sample) {
                val strokes = KeyboardLayoutEngine.strokesForChar(ch, layout)
                assertTrue("Missing mapping for '$ch' on $layout", strokes.isNotEmpty())
            }
        }
    }
}
