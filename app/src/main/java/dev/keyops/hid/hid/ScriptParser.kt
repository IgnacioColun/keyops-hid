package dev.keyops.hid.hid

import dev.keyops.hid.model.ExecutionMode
import dev.keyops.hid.model.HidKeyStroke
import dev.keyops.hid.model.KeyboardLayout
import dev.keyops.hid.model.ScriptEntry
import java.util.Locale

sealed interface HidAction {
    data class TypeText(val text: String, val strokes: List<HidKeyStroke>) : HidAction
    data class KeyCombo(val label: String, val stroke: HidKeyStroke) : HidAction
    data class Delay(val durationMs: Long) : HidAction
}

/**
 * Compiles high-level commands, raw text, and DuckyScript macros into
 * executable HID actions for the selected target keyboard layout.
 */
object ScriptParser {

    fun compile(
        script: ScriptEntry,
        layout: KeyboardLayout,
        lineDelayMs: Long
    ): List<HidAction> = compilePayload(
        payload = script.payload,
        mode = script.mode,
        layout = layout,
        lineDelayMs = lineDelayMs
    )

    fun compilePayload(
        payload: String,
        mode: ExecutionMode,
        layout: KeyboardLayout,
        lineDelayMs: Long = 120L
    ): List<HidAction> = when (mode) {
        ExecutionMode.SHELL_COMMAND -> compileShellCommand(payload, layout, lineDelayMs)
        ExecutionMode.RAW_TEXT -> compileRawText(payload, layout)
        ExecutionMode.MACRO_SCRIPT -> compileMacroScript(payload, layout)
    }

    private fun compileShellCommand(
        payload: String,
        layout: KeyboardLayout,
        lineDelayMs: Long
    ): List<HidAction> {
        val lines = payload.replace("\r\n", "\n")
            .split('\n')
            .map { it.trimEnd() }
            .filter { it.isNotEmpty() }

        if (lines.isEmpty()) return emptyList()

        return buildList {
            lines.forEachIndexed { index, line ->
                add(HidAction.TypeText(line, KeyboardLayoutEngine.encodeText(line, layout)))
                add(HidAction.KeyCombo("ENTER", HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_ENTER)))
                if (index < lines.lastIndex && lineDelayMs > 0) {
                    add(HidAction.Delay(lineDelayMs))
                }
            }
        }
    }

    private fun compileRawText(payload: String, layout: KeyboardLayout): List<HidAction> {
        val normalized = payload.replace("\r\n", "\n")
        if (normalized.isEmpty()) return emptyList()
        return listOf(HidAction.TypeText(normalized, KeyboardLayoutEngine.encodeText(normalized, layout)))
    }

    private fun compileMacroScript(payload: String, layout: KeyboardLayout): List<HidAction> {
        val actions = mutableListOf<HidAction>()
        var defaultDelayMs = 0L
        var lastRepeatableAction: HidAction? = null

        val lines = payload.replace("\r\n", "\n").split('\n')
        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            if (trimmed.startsWith("#") || trimmed.uppercase(Locale.ROOT).let {
                    it == "REM" || it.startsWith("REM ")
                }
            ) {
                continue
            }

            val splitIndex = trimmed.indexOfFirst { it.isWhitespace() }
            val directive = if (splitIndex == -1) trimmed else trimmed.substring(0, splitIndex)
            val arg = if (splitIndex == -1) "" else trimmed.substring(splitIndex + 1)
            val upperDir = directive.uppercase(Locale.ROOT)

            when (upperDir) {
                "DEFAULT_DELAY", "DEFAULTDELAY" -> {
                    defaultDelayMs = arg.trim().toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    continue
                }

                "DELAY" -> {
                    val delay = arg.trim().toLongOrNull()?.coerceAtLeast(0L) ?: 100L
                    val action = HidAction.Delay(delay)
                    actions += action
                    lastRepeatableAction = action
                    continue
                }

                "REPEAT" -> {
                    val count = arg.trim().toIntOrNull()?.coerceIn(1, 500) ?: 1
                    val target = lastRepeatableAction
                    if (target != null) {
                        repeat(count) {
                            actions += target
                            if (defaultDelayMs > 0) actions += HidAction.Delay(defaultDelayMs)
                        }
                    }
                    continue
                }

                "STRING" -> {
                    val action = HidAction.TypeText(arg, KeyboardLayoutEngine.encodeText(arg, layout))
                    actions += action
                    lastRepeatableAction = action
                }

                "STRINGLN" -> {
                    val textAction = HidAction.TypeText(arg, KeyboardLayoutEngine.encodeText(arg, layout))
                    val enterAction = HidAction.KeyCombo("ENTER", HidKeyStroke(HidKeyCodes.MOD_NONE, HidKeyCodes.KEY_ENTER))
                    actions += textAction
                    actions += enterAction
                    lastRepeatableAction = textAction
                }

                else -> {
                    val combo = parseComboLine(trimmed, layout)
                    if (combo != null) {
                        actions += combo
                        lastRepeatableAction = combo
                    }
                }
            }

            if (defaultDelayMs > 0) {
                actions += HidAction.Delay(defaultDelayMs)
            }
        }

        return actions
    }

    fun parseComboLine(line: String, layout: KeyboardLayout = KeyboardLayout.EN_US): HidAction.KeyCombo? {
        val tokens = line.trim()
            .replace("+", " ")
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }

        if (tokens.isEmpty()) return null

        var modifierMask = HidKeyCodes.MOD_NONE
        var keyCode = 0

        for (token in tokens) {
            val mod = HidKeyCodes.resolveModifier(token)
            if (mod != null) {
                modifierMask = modifierMask or mod
                continue
            }

            val namedKey = HidKeyCodes.resolveKey(token)
            if (namedKey != null) {
                keyCode = namedKey
                continue
            }

            if (token.length == 1) {
                val strokes = KeyboardLayoutEngine.strokesForChar(token[0], layout)
                if (strokes.isNotEmpty()) {
                    modifierMask = modifierMask or strokes.first().modifierMask
                    keyCode = strokes.first().keyCode
                }
            }
        }

        if (modifierMask == HidKeyCodes.MOD_NONE && keyCode == 0) return null
        return HidAction.KeyCombo(line.trim().uppercase(Locale.ROOT), HidKeyStroke(modifierMask, keyCode))
    }
}
