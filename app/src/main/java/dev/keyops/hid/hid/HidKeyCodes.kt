package dev.keyops.hid.hid

import java.util.Locale

/**
 * USB HID Usage Page 0x07 (Keyboard/Keypad) scan codes and modifier bitmasks.
 */
object HidKeyCodes {

    // Modifier bitmasks (Byte 0)
    const val MOD_NONE = 0x00
    const val MOD_LCTRL = 0x01
    const val MOD_LSHIFT = 0x02
    const val MOD_LALT = 0x04
    const val MOD_LGUI = 0x08
    const val MOD_RCTRL = 0x10
    const val MOD_RSHIFT = 0x20
    const val MOD_RALT = 0x40 // AltGr
    const val MOD_RGUI = 0x80

    // Letters A..Z (0x04..0x1D)
    const val KEY_A = 0x04
    const val KEY_B = 0x05
    const val KEY_C = 0x06
    const val KEY_D = 0x07
    const val KEY_E = 0x08
    const val KEY_F = 0x09
    const val KEY_G = 0x0A
    const val KEY_H = 0x0B
    const val KEY_I = 0x0C
    const val KEY_J = 0x0D
    const val KEY_K = 0x0E
    const val KEY_L = 0x0F
    const val KEY_M = 0x10
    const val KEY_N = 0x11
    const val KEY_O = 0x12
    const val KEY_P = 0x13
    const val KEY_Q = 0x14
    const val KEY_R = 0x15
    const val KEY_S = 0x16
    const val KEY_T = 0x17
    const val KEY_U = 0x18
    const val KEY_V = 0x19
    const val KEY_W = 0x1A
    const val KEY_X = 0x1B
    const val KEY_Y = 0x1C
    const val KEY_Z = 0x1D

    // Number row 1..0 (0x1E..0x27)
    const val KEY_1 = 0x1E
    const val KEY_2 = 0x1F
    const val KEY_3 = 0x20
    const val KEY_4 = 0x21
    const val KEY_5 = 0x22
    const val KEY_6 = 0x23
    const val KEY_7 = 0x24
    const val KEY_8 = 0x25
    const val KEY_9 = 0x26
    const val KEY_0 = 0x27

    // Control & whitespace
    const val KEY_ENTER = 0x28
    const val KEY_ESC = 0x29
    const val KEY_BACKSPACE = 0x2A
    const val KEY_TAB = 0x2B
    const val KEY_SPACE = 0x2C

    // Punctuation (physical US positions)
    const val KEY_MINUS = 0x2D
    const val KEY_EQUAL = 0x2E
    const val KEY_LBRACE = 0x2F
    const val KEY_RBRACE = 0x30
    const val KEY_BACKSLASH = 0x31
    const val KEY_NON_US_HASH = 0x32
    const val KEY_SEMICOLON = 0x33
    const val KEY_APOSTROPHE = 0x34
    const val KEY_GRAVE = 0x35
    const val KEY_COMMA = 0x36
    const val KEY_DOT = 0x37
    const val KEY_SLASH = 0x38
    const val KEY_CAPS_LOCK = 0x39

    // Function keys F1..F12
    const val KEY_F1 = 0x3A
    const val KEY_F2 = 0x3B
    const val KEY_F3 = 0x3C
    const val KEY_F4 = 0x3D
    const val KEY_F5 = 0x3E
    const val KEY_F6 = 0x3F
    const val KEY_F7 = 0x40
    const val KEY_F8 = 0x41
    const val KEY_F9 = 0x42
    const val KEY_F10 = 0x43
    const val KEY_F11 = 0x44
    const val KEY_F12 = 0x45

    // Navigation & system
    const val KEY_PRINTSCREEN = 0x46
    const val KEY_SCROLL_LOCK = 0x47
    const val KEY_PAUSE = 0x48
    const val KEY_INSERT = 0x49
    const val KEY_HOME = 0x4A
    const val KEY_PAGE_UP = 0x4B
    const val KEY_DELETE = 0x4C
    const val KEY_END = 0x4D
    const val KEY_PAGE_DOWN = 0x4E
    const val KEY_RIGHT = 0x4F
    const val KEY_LEFT = 0x50
    const val KEY_DOWN = 0x51
    const val KEY_UP = 0x52
    const val KEY_NUM_LOCK = 0x53
    const val KEY_NON_US_BACKSLASH = 0x64
    const val KEY_APPLICATION = 0x65

    private val modifierNames: Map<String, Int> = mapOf(
        "CTRL" to MOD_LCTRL,
        "CONTROL" to MOD_LCTRL,
        "LCTRL" to MOD_LCTRL,
        "RCTRL" to MOD_RCTRL,
        "SHIFT" to MOD_LSHIFT,
        "LSHIFT" to MOD_LSHIFT,
        "RSHIFT" to MOD_RSHIFT,
        "ALT" to MOD_LALT,
        "LALT" to MOD_LALT,
        "RALT" to MOD_RALT,
        "ALTGR" to MOD_RALT,
        "GUI" to MOD_LGUI,
        "WINDOWS" to MOD_LGUI,
        "WIN" to MOD_LGUI,
        "SUPER" to MOD_LGUI,
        "CMD" to MOD_LGUI,
        "META" to MOD_LGUI,
        "RGUI" to MOD_RGUI
    )

    private val keyNames: Map<String, Int> = buildMap {
        for (c in 'A'..'Z') {
            put(c.toString(), KEY_A + (c - 'A'))
        }
        for (c in '1'..'9') {
            put(c.toString(), KEY_1 + (c - '1'))
        }
        put("0", KEY_0)
        put("ENTER", KEY_ENTER)
        put("RETURN", KEY_ENTER)
        put("ESC", KEY_ESC)
        put("ESCAPE", KEY_ESC)
        put("BACKSPACE", KEY_BACKSPACE)
        put("BKSP", KEY_BACKSPACE)
        put("TAB", KEY_TAB)
        put("SPACE", KEY_SPACE)
        put("CAPSLOCK", KEY_CAPS_LOCK)
        put("NUMLOCK", KEY_NUM_LOCK)
        put("SCROLLLOCK", KEY_SCROLL_LOCK)
        put("PRINTSCREEN", KEY_PRINTSCREEN)
        put("PRTSC", KEY_PRINTSCREEN)
        put("SYSRQ", KEY_PRINTSCREEN)
        put("PAUSE", KEY_PAUSE)
        put("BREAK", KEY_PAUSE)
        put("INSERT", KEY_INSERT)
        put("INS", KEY_INSERT)
        put("HOME", KEY_HOME)
        put("PAGEUP", KEY_PAGE_UP)
        put("PGUP", KEY_PAGE_UP)
        put("DELETE", KEY_DELETE)
        put("DEL", KEY_DELETE)
        put("SUPR", KEY_DELETE)
        put("END", KEY_END)
        put("PAGEDOWN", KEY_PAGE_DOWN)
        put("PGDN", KEY_PAGE_DOWN)
        put("RIGHT", KEY_RIGHT)
        put("RIGHTARROW", KEY_RIGHT)
        put("LEFT", KEY_LEFT)
        put("LEFTARROW", KEY_LEFT)
        put("DOWN", KEY_DOWN)
        put("DOWNARROW", KEY_DOWN)
        put("UP", KEY_UP)
        put("UPARROW", KEY_UP)
        put("MENU", KEY_APPLICATION)
        put("APP", KEY_APPLICATION)
        for (n in 1..12) {
            put("F$n", KEY_F1 + (n - 1))
        }
    }

    fun resolveModifier(token: String): Int? =
        modifierNames[token.trim().uppercase(Locale.ROOT)]

    fun resolveKey(token: String): Int? =
        keyNames[token.trim().uppercase(Locale.ROOT)]
}
