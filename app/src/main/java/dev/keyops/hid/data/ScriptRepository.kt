package dev.keyops.hid.data

import android.content.Context
import dev.keyops.hid.model.ExecutionMode
import dev.keyops.hid.model.KeyOpsArchive
import dev.keyops.hid.model.KeyboardLayout
import dev.keyops.hid.model.ScriptCategory
import dev.keyops.hid.model.ScriptEntry
import dev.keyops.hid.model.SpeedProfile
import dev.keyops.hid.model.TargetOs
import dev.keyops.hid.model.TerminalThemeMode
import dev.keyops.hid.model.TransportType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Serializable
data class UserPreferences(
    val themeMode: TerminalThemeMode = TerminalThemeMode.MATRIX_GREEN,
    val keyboardLayout: KeyboardLayout = KeyboardLayout.ES_LATAM,
    val speedProfile: SpeedProfile = SpeedProfile.FAST,
    val preferredTransport: TransportType = TransportType.BLUETOOTH_HID,
    val hexTraceEnabled: Boolean = true
)

class ScriptRepository(context: Context) {

    private val appContext = context.applicationContext
    private val scriptsFile = File(appContext.filesDir, "keyops_scripts_v1.json")
    private val prefsFile = File(appContext.filesDir, "keyops_prefs_v1.json")

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadScripts(): List<ScriptEntry> {
        if (!scriptsFile.exists()) {
            val defaults = DefaultScripts.builtInScripts
            saveScripts(defaults)
            return defaults
        }
        return try {
            val saved = json.decodeFromString<List<ScriptEntry>>(scriptsFile.readText())
            mergeWithNewBuiltIns(saved)
        } catch (_: Exception) {
            DefaultScripts.builtInScripts
        }
    }

    private fun mergeWithNewBuiltIns(existing: List<ScriptEntry>): List<ScriptEntry> {
        val existingIds = existing.mapTo(HashSet()) { it.id }
        val missingBuiltIns = DefaultScripts.builtInScripts.filter { it.id !in existingIds }
        return if (missingBuiltIns.isEmpty()) existing else {
            (existing + missingBuiltIns).also { saveScripts(it) }
        }
    }

    fun saveScripts(scripts: List<ScriptEntry>) {
        runCatching {
            val temp = File(appContext.filesDir, "keyops_scripts_v1.tmp")
            temp.writeText(json.encodeToString(scripts))
            temp.renameTo(scriptsFile)
        }
    }

    fun resetBuiltInDefaults(current: List<ScriptEntry>): List<ScriptEntry> {
        val customOnly = current.filter { !it.isBuiltIn }
        val merged = DefaultScripts.builtInScripts + customOnly
        saveScripts(merged)
        return merged
    }

    fun loadPreferences(): UserPreferences {
        if (!prefsFile.exists()) return UserPreferences()
        return runCatching {
            json.decodeFromString<UserPreferences>(prefsFile.readText())
        }.getOrDefault(UserPreferences())
    }

    fun savePreferences(prefs: UserPreferences) {
        runCatching {
            prefsFile.writeText(json.encodeToString(prefs))
        }
    }

    fun exportArchiveJson(scripts: List<ScriptEntry>): String {
        val archive = KeyOpsArchive(
            schemaVersion = 1,
            exportedAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()),
            scripts = scripts
        )
        return json.encodeToString(archive)
    }

    fun importPayload(rawText: String, fallbackName: String = "Script Importado"): List<ScriptEntry> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return emptyList()

        if (trimmed.startsWith("{")) {
            val archive = json.decodeFromString<KeyOpsArchive>(trimmed)
            return archive.scripts.map {
                if (it.id.isBlank()) it.copy(id = "imp_${UUID.randomUUID().toString().take(8)}") else it
            }
        }
        if (trimmed.startsWith("[")) {
            return json.decodeFromString<List<ScriptEntry>>(trimmed)
        }

        // Plain text / DuckyScript import
        val looksLikeDucky = trimmed.lines().any { line ->
            val u = line.trim().uppercase(Locale.ROOT)
            u.startsWith("STRING ") || u.startsWith("STRINGLN ") || u.startsWith("DELAY ") ||
                u.startsWith("GUI ") || u.startsWith("REM ") || u == "ENTER"
        }

        return listOf(
            ScriptEntry(
                id = "imp_${UUID.randomUUID().toString().take(8)}",
                name = fallbackName,
                category = ScriptCategory.CUSTOM,
                targetOs = TargetOs.CROSS_PLATFORM,
                mode = if (looksLikeDucky) ExecutionMode.MACRO_SCRIPT else ExecutionMode.SHELL_COMMAND,
                payload = trimmed,
                description = if (looksLikeDucky) "Macro DuckyScript importada" else "Comando importado",
                isBuiltIn = false
            )
        )
    }
}
