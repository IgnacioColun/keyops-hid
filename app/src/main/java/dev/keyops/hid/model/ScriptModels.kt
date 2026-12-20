package dev.keyops.hid.model

import kotlinx.serialization.Serializable

@Serializable
enum class ScriptCategory(val code: String, val label: String) {
    OOBE_WINDOWS("OOBE", "Windows OOBE"),
    DIAGNOSTICS("DIAG", "Diagnóstico / Repair"),
    NETWORK("NET", "Redes & Wi-Fi"),
    POWERSHELL("PS1", "PowerShell"),
    LINUX_OPS("LINUX", "Linux Ops"),
    BIOS_RECOVERY("BIOS", "BIOS / Emergencia"),
    SECURITY_AUDIT("AUDIT", "Auditoría / Claves"),
    CUSTOM("CUSTOM", "Personalizados")
}

@Serializable
enum class TargetOs(val badge: String) {
    WINDOWS("WIN"),
    LINUX("LNX"),
    BIOS_UEFI("BIOS"),
    CROSS_PLATFORM("ALL")
}

@Serializable
enum class ExecutionMode(val code: String, val label: String) {
    SHELL_COMMAND("CMD", "Comando / Script Línea"),
    MACRO_SCRIPT("MACRO", "Macro DuckyScript"),
    RAW_TEXT("RAW", "Texto Literal")
}

@Serializable
data class ScriptEntry(
    val id: String,
    val name: String,
    val category: ScriptCategory,
    val targetOs: TargetOs,
    val mode: ExecutionMode,
    val payload: String,
    val description: String,
    val requiresAdminHint: Boolean = false,
    val favorite: Boolean = false,
    val isBuiltIn: Boolean = false,
    val usageCount: Int = 0
)

@Serializable
data class KeyOpsArchive(
    val schemaVersion: Int = 1,
    val exportedAt: String,
    val scripts: List<ScriptEntry>
)
