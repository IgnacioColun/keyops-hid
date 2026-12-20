package dev.keyops.hid.hid

import dev.keyops.hid.hid.HidKeyCodes.KEY_0
import dev.keyops.hid.hid.HidKeyCodes.KEY_1
import dev.keyops.hid.hid.HidKeyCodes.KEY_2
import dev.keyops.hid.hid.HidKeyCodes.KEY_3
import dev.keyops.hid.hid.HidKeyCodes.KEY_4
import dev.keyops.hid.hid.HidKeyCodes.KEY_5
import dev.keyops.hid.hid.HidKeyCodes.KEY_6
import dev.keyops.hid.hid.HidKeyCodes.KEY_7
import dev.keyops.hid.hid.HidKeyCodes.KEY_8
import dev.keyops.hid.hid.HidKeyCodes.KEY_9
import dev.keyops.hid.hid.HidKeyCodes.KEY_A
import dev.keyops.hid.hid.HidKeyCodes.KEY_APOSTROPHE
import dev.keyops.hid.hid.HidKeyCodes.KEY_BACKSLASH
import dev.keyops.hid.hid.HidKeyCodes.KEY_COMMA
import dev.keyops.hid.hid.HidKeyCodes.KEY_DOT
import dev.keyops.hid.hid.HidKeyCodes.KEY_E
import dev.keyops.hid.hid.HidKeyCodes.KEY_ENTER
import dev.keyops.hid.hid.HidKeyCodes.KEY_EQUAL
import dev.keyops.hid.hid.HidKeyCodes.KEY_GRAVE
import dev.keyops.hid.hid.HidKeyCodes.KEY_I
import dev.keyops.hid.hid.HidKeyCodes.KEY_LBRACE
import dev.keyops.hid.hid.HidKeyCodes.KEY_MINUS
import dev.keyops.hid.hid.HidKeyCodes.KEY_N
import dev.keyops.hid.hid.HidKeyCodes.KEY_NON_US_BACKSLASH
import dev.keyops.hid.hid.HidKeyCodes.KEY_NON_US_HASH
import dev.keyops.hid.hid.HidKeyCodes.KEY_O
import dev.keyops.hid.hid.HidKeyCodes.KEY_Q
import dev.keyops.hid.hid.HidKeyCodes.KEY_RBRACE
import dev.keyops.hid.hid.HidKeyCodes.KEY_SEMICOLON
import dev.keyops.hid.hid.HidKeyCodes.KEY_SLASH
import dev.keyops.hid.hid.HidKeyCodes.KEY_SPACE
import dev.keyops.hid.hid.HidKeyCodes.KEY_TAB
import dev.keyops.hid.hid.HidKeyCodes.KEY_U
import dev.keyops.hid.hid.HidKeyCodes.MOD_LSHIFT
import dev.keyops.hid.hid.HidKeyCodes.MOD_NONE
import dev.keyops.hid.hid.HidKeyCodes.MOD_RALT
import dev.keyops.hid.model.HidKeyStroke
import dev.keyops.hid.model.KeyboardLayout

/**
 * Translates Unicode characters into exact sequences of USB HID keystrokes
 * according to the target host's OS keyboard layout.
 */
object KeyboardLayoutEngine {

    private fun single(keyCode: Int, mod: Int = MOD_NONE): List<HidKeyStroke> =
        listOf(HidKeyStroke(mod, keyCode))

    private fun seq(vararg strokes: HidKeyStroke): List<HidKeyStroke> = strokes.toList()

    private fun mapAlphaDigitCommon(ch: Char): List<HidKeyStroke>? = when (ch) {
        in 'a'..'z' -> single(KEY_A + (ch - 'a'), MOD_NONE)
        in 'A'..'Z' -> single(KEY_A + (ch - 'A'), MOD_LSHIFT)
        in '1'..'9' -> single(KEY_1 + (ch - '1'), MOD_NONE)
        '0' -> single(KEY_0, MOD_NONE)
        ' ' -> single(KEY_SPACE, MOD_NONE)
        '\n' -> single(KEY_ENTER, MOD_NONE)
        '\t' -> single(KEY_TAB, MOD_NONE)
        else -> null
    }

    fun strokesForChar(ch: Char, layout: KeyboardLayout): List<HidKeyStroke> {
        if (ch == '\r') return emptyList()
        mapAlphaDigitCommon(ch)?.let { return it }

        return when (layout) {
            KeyboardLayout.EN_US -> mapEnUs(ch)
            KeyboardLayout.ES_LATAM -> mapEsLatam(ch)
            KeyboardLayout.ES_ES -> mapEsSpain(ch)
        }
    }

    fun encodeText(text: String, layout: KeyboardLayout): List<HidKeyStroke> =
        buildList {
            for (ch in text) {
                addAll(strokesForChar(ch, layout))
            }
        }

    private fun mapEnUs(ch: Char): List<HidKeyStroke> = when (ch) {
        '!' -> single(KEY_1, MOD_LSHIFT)
        '@' -> single(KEY_2, MOD_LSHIFT)
        '#' -> single(KEY_3, MOD_LSHIFT)
        '$' -> single(KEY_4, MOD_LSHIFT)
        '%' -> single(KEY_5, MOD_LSHIFT)
        '^' -> single(KEY_6, MOD_LSHIFT)
        '&' -> single(KEY_7, MOD_LSHIFT)
        '*' -> single(KEY_8, MOD_LSHIFT)
        '(' -> single(KEY_9, MOD_LSHIFT)
        ')' -> single(KEY_0, MOD_LSHIFT)
        '-' -> single(KEY_MINUS)
        '_' -> single(KEY_MINUS, MOD_LSHIFT)
        '=' -> single(KEY_EQUAL)
        '+' -> single(KEY_EQUAL, MOD_LSHIFT)
        '[' -> single(KEY_LBRACE)
        '{' -> single(KEY_LBRACE, MOD_LSHIFT)
        ']' -> single(KEY_RBRACE)
        '}' -> single(KEY_RBRACE, MOD_LSHIFT)
        '\\' -> single(KEY_BACKSLASH)
        '|' -> single(KEY_BACKSLASH, MOD_LSHIFT)
        ';' -> single(KEY_SEMICOLON)
        ':' -> single(KEY_SEMICOLON, MOD_LSHIFT)
        '\'' -> single(KEY_APOSTROPHE)
        '"' -> single(KEY_APOSTROPHE, MOD_LSHIFT)
        '`' -> single(KEY_GRAVE)
        '~' -> single(KEY_GRAVE, MOD_LSHIFT)
        ',' -> single(KEY_COMMA)
        '<' -> single(KEY_COMMA, MOD_LSHIFT)
        '.' -> single(KEY_DOT)
        '>' -> single(KEY_DOT, MOD_LSHIFT)
        '/' -> single(KEY_SLASH)
        '?' -> single(KEY_SLASH, MOD_LSHIFT)
        else -> emptyList()
    }

    /**
     * Windows / Linux Spanish (Latin America) layout (kbdla).
     */
    private fun mapEsLatam(ch: Char): List<HidKeyStroke> = when (ch) {
        '|' -> single(KEY_GRAVE)
        '°' -> single(KEY_GRAVE, MOD_LSHIFT)
        '¬' -> single(KEY_GRAVE, MOD_RALT)
        '!' -> single(KEY_1, MOD_LSHIFT)
        '"' -> single(KEY_2, MOD_LSHIFT)
        '#' -> single(KEY_3, MOD_LSHIFT)
        '$' -> single(KEY_4, MOD_LSHIFT)
        '%' -> single(KEY_5, MOD_LSHIFT)
        '&' -> single(KEY_6, MOD_LSHIFT)
        '/' -> single(KEY_7, MOD_LSHIFT)
        '(' -> single(KEY_8, MOD_LSHIFT)
        ')' -> single(KEY_9, MOD_LSHIFT)
        '=' -> single(KEY_0, MOD_LSHIFT)
        '\'' -> single(KEY_MINUS)
        '?' -> single(KEY_MINUS, MOD_LSHIFT)
        '\\' -> single(KEY_MINUS, MOD_RALT)
        '¿' -> single(KEY_EQUAL)
        '¡' -> single(KEY_EQUAL, MOD_LSHIFT)
        '@' -> single(KEY_Q, MOD_RALT)
        '+' -> single(KEY_RBRACE)
        '*' -> single(KEY_RBRACE, MOD_LSHIFT)
        '~' -> single(KEY_RBRACE, MOD_RALT)
        'ñ' -> single(KEY_SEMICOLON)
        'Ñ' -> single(KEY_SEMICOLON, MOD_LSHIFT)
        '{' -> single(KEY_APOSTROPHE)
        '[' -> single(KEY_APOSTROPHE, MOD_LSHIFT)
        '^' -> single(KEY_APOSTROPHE, MOD_RALT)
        '}' -> single(KEY_NON_US_HASH)
        ']' -> single(KEY_NON_US_HASH, MOD_LSHIFT)
        '`' -> single(KEY_NON_US_HASH, MOD_RALT)
        '<' -> single(KEY_NON_US_BACKSLASH)
        '>' -> single(KEY_NON_US_BACKSLASH, MOD_LSHIFT)
        ',' -> single(KEY_COMMA)
        ';' -> single(KEY_COMMA, MOD_LSHIFT)
        '.' -> single(KEY_DOT)
        ':' -> single(KEY_DOT, MOD_LSHIFT)
        '-' -> single(KEY_SLASH)
        '_' -> single(KEY_SLASH, MOD_LSHIFT)
        // Accented vowels via dead acute (KEY_LBRACE)
        'á' -> seq(HidKeyStroke(MOD_NONE, KEY_LBRACE), HidKeyStroke(MOD_NONE, KEY_A))
        'é' -> seq(HidKeyStroke(MOD_NONE, KEY_LBRACE), HidKeyStroke(MOD_NONE, KEY_E))
        'í' -> seq(HidKeyStroke(MOD_NONE, KEY_LBRACE), HidKeyStroke(MOD_NONE, KEY_I))
        'ó' -> seq(HidKeyStroke(MOD_NONE, KEY_LBRACE), HidKeyStroke(MOD_NONE, KEY_O))
        'ú' -> seq(HidKeyStroke(MOD_NONE, KEY_LBRACE), HidKeyStroke(MOD_NONE, KEY_U))
        'Á' -> seq(HidKeyStroke(MOD_NONE, KEY_LBRACE), HidKeyStroke(MOD_LSHIFT, KEY_A))
        'É' -> seq(HidKeyStroke(MOD_NONE, KEY_LBRACE), HidKeyStroke(MOD_LSHIFT, KEY_E))
        'Í' -> seq(HidKeyStroke(MOD_NONE, KEY_LBRACE), HidKeyStroke(MOD_LSHIFT, KEY_I))
        'Ó' -> seq(HidKeyStroke(MOD_NONE, KEY_LBRACE), HidKeyStroke(MOD_LSHIFT, KEY_O))
        'Ú' -> seq(HidKeyStroke(MOD_NONE, KEY_LBRACE), HidKeyStroke(MOD_LSHIFT, KEY_U))
        'ü' -> seq(HidKeyStroke(MOD_LSHIFT, KEY_LBRACE), HidKeyStroke(MOD_NONE, KEY_U))
        'Ü' -> seq(HidKeyStroke(MOD_LSHIFT, KEY_LBRACE), HidKeyStroke(MOD_LSHIFT, KEY_U))
        else -> emptyList()
    }

    /**
     * Windows / Linux Spanish (Spain) layout (kbdes).
     */
    private fun mapEsSpain(ch: Char): List<HidKeyStroke> = when (ch) {
        'º' -> single(KEY_GRAVE)
        'ª' -> single(KEY_GRAVE, MOD_LSHIFT)
        '\\' -> single(KEY_GRAVE, MOD_RALT)
        '!' -> single(KEY_1, MOD_LSHIFT)
        '|' -> single(KEY_1, MOD_RALT)
        '"' -> single(KEY_2, MOD_LSHIFT)
        '@' -> single(KEY_2, MOD_RALT)
        '·' -> single(KEY_3, MOD_LSHIFT)
        '#' -> single(KEY_3, MOD_RALT)
        '$' -> single(KEY_4, MOD_LSHIFT)
        '~' -> single(KEY_4, MOD_RALT)
        '%' -> single(KEY_5, MOD_LSHIFT)
        '&' -> single(KEY_6, MOD_LSHIFT)
        '¬' -> single(KEY_6, MOD_RALT)
        '/' -> single(KEY_7, MOD_LSHIFT)
        '(' -> single(KEY_8, MOD_LSHIFT)
        ')' -> single(KEY_9, MOD_LSHIFT)
        '=' -> single(KEY_0, MOD_LSHIFT)
        '\'' -> single(KEY_MINUS)
        '?' -> single(KEY_MINUS, MOD_LSHIFT)
        '¡' -> single(KEY_EQUAL)
        '¿' -> single(KEY_EQUAL, MOD_LSHIFT)
        '`' -> seq(HidKeyStroke(MOD_NONE, KEY_LBRACE), HidKeyStroke(MOD_NONE, KEY_SPACE))
        '^' -> seq(HidKeyStroke(MOD_LSHIFT, KEY_LBRACE), HidKeyStroke(MOD_NONE, KEY_SPACE))
        '[' -> single(KEY_LBRACE, MOD_RALT)
        '+' -> single(KEY_RBRACE)
        '*' -> single(KEY_RBRACE, MOD_LSHIFT)
        ']' -> single(KEY_RBRACE, MOD_RALT)
        'ñ' -> single(KEY_SEMICOLON)
        'Ñ' -> single(KEY_SEMICOLON, MOD_LSHIFT)
        '{' -> single(KEY_APOSTROPHE, MOD_RALT)
        'ç' -> single(KEY_NON_US_HASH)
        'Ç' -> single(KEY_NON_US_HASH, MOD_LSHIFT)
        '}' -> single(KEY_NON_US_HASH, MOD_RALT)
        '<' -> single(KEY_NON_US_BACKSLASH)
        '>' -> single(KEY_NON_US_BACKSLASH, MOD_LSHIFT)
        ',' -> single(KEY_COMMA)
        ';' -> single(KEY_COMMA, MOD_LSHIFT)
        '.' -> single(KEY_DOT)
        ':' -> single(KEY_DOT, MOD_LSHIFT)
        '-' -> single(KEY_SLASH)
        '_' -> single(KEY_SLASH, MOD_LSHIFT)
        // Accented vowels via dead acute (KEY_APOSTROPHE)
        'á' -> seq(HidKeyStroke(MOD_NONE, KEY_APOSTROPHE), HidKeyStroke(MOD_NONE, KEY_A))
        'é' -> seq(HidKeyStroke(MOD_NONE, KEY_APOSTROPHE), HidKeyStroke(MOD_NONE, KEY_E))
        'í' -> seq(HidKeyStroke(MOD_NONE, KEY_APOSTROPHE), HidKeyStroke(MOD_NONE, KEY_I))
        'ó' -> seq(HidKeyStroke(MOD_NONE, KEY_APOSTROPHE), HidKeyStroke(MOD_NONE, KEY_O))
        'ú' -> seq(HidKeyStroke(MOD_NONE, KEY_APOSTROPHE), HidKeyStroke(MOD_NONE, KEY_U))
        'Á' -> seq(HidKeyStroke(MOD_NONE, KEY_APOSTROPHE), HidKeyStroke(MOD_LSHIFT, KEY_A))
        'É' -> seq(HidKeyStroke(MOD_NONE, KEY_APOSTROPHE), HidKeyStroke(MOD_LSHIFT, KEY_E))
        'Í' -> seq(HidKeyStroke(MOD_NONE, KEY_APOSTROPHE), HidKeyStroke(MOD_LSHIFT, KEY_I))
        'Ó' -> seq(HidKeyStroke(MOD_NONE, KEY_APOSTROPHE), HidKeyStroke(MOD_LSHIFT, KEY_O))
        'Ú' -> seq(HidKeyStroke(MOD_NONE, KEY_APOSTROPHE), HidKeyStroke(MOD_LSHIFT, KEY_U))
        'ü' -> seq(HidKeyStroke(MOD_LSHIFT, KEY_APOSTROPHE), HidKeyStroke(MOD_NONE, KEY_U))
        'Ü' -> seq(HidKeyStroke(MOD_LSHIFT, KEY_APOSTROPHE), HidKeyStroke(MOD_LSHIFT, KEY_U))
        else -> emptyList()
    }
}
