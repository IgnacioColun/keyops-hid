package dev.keyops.hid.data

import dev.keyops.hid.model.ExecutionMode
import dev.keyops.hid.model.ScriptCategory
import dev.keyops.hid.model.ScriptEntry
import dev.keyops.hid.model.TargetOs

object DefaultScripts {

    val builtInScripts: List<ScriptEntry> = listOf(
        // --- WINDOWS OOBE ---
        ScriptEntry(
            id = "oobe_bypassnro",
            name = "Win11 OOBE BypassNRO (Cuenta Local)",
            category = ScriptCategory.OOBE_WINDOWS,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.MACRO_SCRIPT,
            payload = """
                REM Abre consola en pantalla OOBE y desactiva requisito de red/cuenta MS
                SHIFT F10
                DELAY 900
                STRINGLN oobe\bypassnro
            """.trimIndent(),
            description = "En OOBE de Windows 11 abre CMD (Shift+F10), ejecuta oobe\\bypassnro y reinicia para permitir cuenta local sin internet.",
            requiresAdminHint = false,
            favorite = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "oobe_ms_cxh_local",
            name = "Win11 OOBE LocalOnly (ms-cxh)",
            category = ScriptCategory.OOBE_WINDOWS,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.MACRO_SCRIPT,
            payload = """
                REM Metodo alternativo para builds recientes de Win11 (24H2+)
                SHIFT F10
                DELAY 900
                STRINGLN start ms-cxh:localonly
            """.trimIndent(),
            description = "Lanza el asistente clásico de creación de usuario local directamente desde CMD en OOBE.",
            requiresAdminHint = false,
            favorite = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "win11_setup_bypass_tpm",
            name = "Win11 Setup Bypass TPM / RAM / SecureBoot",
            category = ScriptCategory.OOBE_WINDOWS,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.MACRO_SCRIPT,
            payload = """
                REM Ejecutar en la pantalla inicial del instalador de Windows 11 (antes de elegir edicion)
                SHIFT F10
                DELAY 900
                STRINGLN reg add HKLM\SYSTEM\Setup\LabConfig /v BypassTPMCheck /t REG_DWORD /d 1 /f
                DELAY 250
                STRINGLN reg add HKLM\SYSTEM\Setup\LabConfig /v BypassRAMCheck /t REG_DWORD /d 1 /f
                DELAY 250
                STRINGLN reg add HKLM\SYSTEM\Setup\LabConfig /v BypassSecureBootCheck /t REG_DWORD /d 1 /f
                DELAY 250
                STRINGLN exit
            """.trimIndent(),
            description = "Desbloquea la instalación de Windows 11 en PCs sin TPM 2.0, menos de 4GB RAM o sin SecureBoot.",
            favorite = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "win_diskpart_list",
            name = "Diskpart: Listar Discos y Volúmenes",
            category = ScriptCategory.DIAGNOSTICS,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = """
                diskpart
                list disk
                list volume
            """.trimIndent(),
            description = "Abre Diskpart durante el formateo para inspeccionar discos y particiones antes de formatear.",
            requiresAdminHint = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "win_post_format_tweaks",
            name = "Post-Formateo Win11: Extensiones + Menú Clásico",
            category = ScriptCategory.POWERSHELL,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "reg add HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\Advanced /v HideFileExt /t REG_DWORD /d 0 /f; reg add \"HKCU\\Software\\Classes\\CLSID\\{86ca1aa0-34aa-4e8b-a509-50c905bae2a2}\\InprocServer32\" /f /ve; powercfg -duplicatescheme e9a42b02-d5df-448d-aa00-03f14749eb61; Stop-Process -Name explorer -Force",
            description = "Muestra extensiones de archivos, restaura el menú contextual clásico y habilita el plan Máximo Rendimiento.",
            requiresAdminHint = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "win_post_format_winget",
            name = "Post-Formateo: Pack Apps Esenciales (WinGet)",
            category = ScriptCategory.POWERSHELL,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "winget install --accept-package-agreements --accept-source-agreements 7zip.7zip VideoLAN.VLC Google.Chrome Notepad++.Notepad++",
            description = "Instala 7-Zip, VLC, Chrome y Notepad++ en silencio tras formatear Windows.",
            favorite = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "win_slmgr_license",
            name = "Ver Estado Detallado Licencia (slmgr /dlv)",
            category = ScriptCategory.DIAGNOSTICS,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "slmgr /dlv",
            description = "Muestra canal de licencia (OEM/Retail/KMS), estado de activación e ID de instalación.",
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "oobe_shift_f10",
            name = "Abrir CMD en Instalación / OOBE",
            category = ScriptCategory.OOBE_WINDOWS,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.MACRO_SCRIPT,
            payload = "SHIFT F10",
            description = "Envía Shift+F10 para invocar Símbolo del Sistema durante la instalación de Windows.",
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "win_admin_cmd",
            name = "Lanzar CMD Administrador (Win+R)",
            category = ScriptCategory.OOBE_WINDOWS,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.MACRO_SCRIPT,
            payload = """
                GUI r
                DELAY 450
                STRING cmd
                DELAY 150
                CTRL+SHIFT+ENTER
            """.trimIndent(),
            description = "Abre Ejecutar (Win+R), escribe cmd y solicita elevación UAC con Ctrl+Shift+Enter.",
            requiresAdminHint = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "win_admin_ps",
            name = "Lanzar PowerShell Admin (Win+R)",
            category = ScriptCategory.OOBE_WINDOWS,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.MACRO_SCRIPT,
            payload = """
                GUI r
                DELAY 450
                STRING powershell
                DELAY 150
                CTRL+SHIFT+ENTER
            """.trimIndent(),
            description = "Abre PowerShell elevado mediante Win+R + Ctrl+Shift+Enter.",
            requiresAdminHint = true,
            isBuiltIn = true
        ),

        // --- DIAGNOSTICS & REPAIR ---
        ScriptEntry(
            id = "diag_dism_sfc",
            name = "Reparación Completa Windows (DISM + SFC)",
            category = ScriptCategory.DIAGNOSTICS,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "DISM /Online /Cleanup-Image /RestoreHealth && sfc /scannow",
            description = "Verifica y repara el almacén de componentes de Windows y archivos de sistema dañados.",
            requiresAdminHint = true,
            favorite = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "diag_winre_bootrec",
            name = "Reparar Arranque MBR/BCD (WinRE)",
            category = ScriptCategory.DIAGNOSTICS,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = """
                bootrec /fixmbr
                bootrec /fixboot
                bootrec /scanos
                bootrec /rebuildbcd
            """.trimIndent(),
            description = "Secuencia clásica de recuperación de arranque en consola WinRE.",
            requiresAdminHint = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "diag_chkdsk_offline",
            name = "CheckDisk Reparación Sector C:",
            category = ScriptCategory.DIAGNOSTICS,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "chkdsk C: /f /r",
            description = "Programa verificación física y lógica del volumen C: en el próximo reinicio.",
            requiresAdminHint = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "diag_hw_inventory_ps",
            name = "Inventario Hardware, BIOS y Discos (PS)",
            category = ScriptCategory.POWERSHELL,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "Get-CimInstance Win32_ComputerSystem | fl Manufacturer,Model,TotalPhysicalMemory; Get-CimInstance Win32_BIOS | fl SMBIOSBIOSVersion,SerialNumber; Get-PhysicalDisk | ft FriendlyName,MediaType,HealthStatus,OperationalStatus,Size",
            description = "Muestra modelo, serie BIOS, RAM total y salud SMART/física de todos los discos en PowerShell.",
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "diag_battery_report",
            name = "Reporte de Salud Batería Windows",
            category = ScriptCategory.DIAGNOSTICS,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "powercfg /batteryreport /output C:\\battery-report.html && start C:\\battery-report.html",
            description = "Genera el historial de capacidad de diseño vs carga completa de la batería y lo abre.",
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "ps_critical_events",
            name = "Últimos 20 Errores Críticos Sistema (PS)",
            category = ScriptCategory.POWERSHELL,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "Get-WinEvent -FilterHashtable @{LogName='System';Level=1,2} -MaxEvents 20 | ft TimeCreated,ProviderName,Id,Message -Wrap",
            description = "Extrae fallos críticos (BSOD, discos, kernel-power) del Visor de Eventos.",
            isBuiltIn = true
        ),

        // --- NETWORK ---
        ScriptEntry(
            id = "net_reset_stack",
            name = "Reset Completo Red TCP/IP + Winsock",
            category = ScriptCategory.NETWORK,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "ipconfig /release && ipconfig /flushdns && netsh winsock reset && netsh int ip reset && ipconfig /renew",
            description = "Limpia caché DNS, restablece catálogo Winsock e interfaz IP y renueva concesión DHCP.",
            requiresAdminHint = true,
            favorite = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "net_wifi_dump_ps",
            name = "Ver Perfiles Wi-Fi y Claves Guardadas (PS)",
            category = ScriptCategory.SECURITY_AUDIT,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "netsh wlan show profiles | Select-String ':\\s+(.+)\$' | ForEach-Object { \$n=\$_.Matches.Groups[1].Value.Trim(); Write-Host \"=== \$n ===\"; netsh wlan show profile name=\"\$n\" key=clear | Select-String 'Contenido|Content' }",
            description = "Auditoría autorizada local: lista todas las redes Wi-Fi guardadas en el PC junto a su clave en texto claro.",
            requiresAdminHint = true,
            favorite = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "net_listening_ports",
            name = "Puertos Activos y PIDs (netstat)",
            category = ScriptCategory.NETWORK,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "netstat -ano | findstr LISTENING",
            description = "Lista todos los puertos TCP en escucha con el PID del proceso asociado.",
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "net_ps_probe",
            name = "Test Conectividad + Ruta + DNS (PS)",
            category = ScriptCategory.NETWORK,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "Test-NetConnection 1.1.1.1 -TraceRoute; Resolve-DnsName cloudflare.com",
            description = "Comprueba enlace WAN, saltos de ruta y resolución DNS desde PowerShell.",
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "net_linux_diag",
            name = "Diagnóstico Red Linux (ip + ss + DNS)",
            category = ScriptCategory.NETWORK,
            targetOs = TargetOs.LINUX,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "ip -br a; echo '---ROUTES---'; ip r; echo '---SOCKETS---'; ss -tulpn; echo '---DNS---'; cat /etc/resolv.conf",
            description = "Resumen rápido de interfaces, tabla de enrutamiento, sockets abiertos y DNS en Linux.",
            isBuiltIn = true
        ),

        // --- LINUX OPS ---
        ScriptEntry(
            id = "linux_sys_health",
            name = "Estado Sistema, Discos y Systemd",
            category = ScriptCategory.LINUX_OPS,
            targetOs = TargetOs.LINUX,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "uname -a; lsblk -f; df -hT; systemctl --failed",
            description = "Muestra versión del kernel, particiones/UUIDs, espacio montado y servicios fallidos.",
            favorite = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "linux_journal_errors",
            name = "Errores Críticos Boot/Kernel (journalctl)",
            category = ScriptCategory.LINUX_OPS,
            targetOs = TargetOs.LINUX,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "journalctl -p 3 -xb --no-pager | tail -n 40",
            description = "Últimos 40 errores de prioridad alta del arranque actual.",
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "linux_nm_wifi_keys",
            name = "Ver Claves Wi-Fi NetworkManager (sudo)",
            category = ScriptCategory.SECURITY_AUDIT,
            targetOs = TargetOs.LINUX,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "sudo grep -rE '^(ssid|psk)=' /etc/NetworkManager/system-connections/",
            description = "Auditoría autorizada: consulta SSID y PSK guardados en NetworkManager.",
            requiresAdminHint = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "linux_sysrq_reisub",
            name = "Reinicio Seguro Kernel (SysRq REISUB)",
            category = ScriptCategory.LINUX_OPS,
            targetOs = TargetOs.LINUX,
            mode = ExecutionMode.MACRO_SCRIPT,
            payload = """
                REM Secuencia segura de emergencia para Linux congelado
                ALT+PRINTSCREEN r
                DELAY 400
                ALT+PRINTSCREEN e
                DELAY 800
                ALT+PRINTSCREEN i
                DELAY 800
                ALT+PRINTSCREEN s
                DELAY 1000
                ALT+PRINTSCREEN u
                DELAY 800
                ALT+PRINTSCREEN b
            """.trimIndent(),
            description = "Envía secuencia Magic SysRq (R-E-I-S-U-B) para sincronizar discos y reiniciar sin corrupción.",
            isBuiltIn = true
        ),

        // --- BIOS / EMERGENCY ---
        ScriptEntry(
            id = "bios_spam_f2_del",
            name = "Ráfaga Entrada BIOS (F2 + DEL x15)",
            category = ScriptCategory.BIOS_RECOVERY,
            targetOs = TargetOs.BIOS_UEFI,
            mode = ExecutionMode.MACRO_SCRIPT,
            payload = """
                REM Ideal sobre USB Gadget / Bridge al encender el PC
                F2
                DELAY 70
                DELETE
                DELAY 70
                REPEAT 14
            """.trimIndent(),
            description = "Dispara ráfagas alternadas de F2 y DEL para entrar al setup BIOS/UEFI en arranques rápidos.",
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "bios_spam_f12",
            name = "Ráfaga Boot Menu (F12 x15)",
            category = ScriptCategory.BIOS_RECOVERY,
            targetOs = TargetOs.BIOS_UEFI,
            mode = ExecutionMode.MACRO_SCRIPT,
            payload = """
                F12
                DELAY 90
                REPEAT 14
            """.trimIndent(),
            description = "Dispara F12 repetidamente durante el POST para abrir el selector de arranque.",
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "hotkey_ctrl_alt_del",
            name = "Enviar Ctrl + Alt + Supr (SAS)",
            category = ScriptCategory.BIOS_RECOVERY,
            targetOs = TargetOs.CROSS_PLATFORM,
            mode = ExecutionMode.MACRO_SCRIPT,
            payload = "CTRL+ALT+DELETE",
            description = "Envía Secure Attention Sequence (desbloqueo de login Windows o reinicio POST).",
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "hotkey_task_mgr",
            name = "Abrir Administrador de Tareas",
            category = ScriptCategory.BIOS_RECOVERY,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.MACRO_SCRIPT,
            payload = "CTRL+SHIFT+ESC",
            description = "Abre directamente Task Manager sin pasar por el menú Ctrl+Alt+Supr.",
            isBuiltIn = true
        ),

        // --- SECURITY / AUDIT ---
        ScriptEntry(
            id = "audit_oem_key",
            name = "Extraer Clave OEM Windows (BIOS MSDM)",
            category = ScriptCategory.SECURITY_AUDIT,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "(Get-CimInstance -Query 'select * from SoftwareLicensingService').OA3xOriginalProductKey",
            description = "Lee la clave de licencia Windows grabada de fábrica en la tabla ACPI MSDM.",
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "audit_bitlocker_status",
            name = "Estado Cifrado BitLocker + Protectores",
            category = ScriptCategory.SECURITY_AUDIT,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "manage-bde -status",
            description = "Muestra estado de cifrado de unidades, algoritmos y protectores TPM/clave.",
            requiresAdminHint = true,
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "audit_local_admins",
            name = "Auditar Cuentas Locales y Administradores",
            category = ScriptCategory.SECURITY_AUDIT,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "net user && net localgroup administrators",
            description = "Lista todos los usuarios locales y los miembros actuales del grupo Administradores.",
            isBuiltIn = true
        ),
        ScriptEntry(
            id = "audit_vss_shadows",
            name = "Listar Puntos de Restauración (VSS)",
            category = ScriptCategory.SECURITY_AUDIT,
            targetOs = TargetOs.WINDOWS,
            mode = ExecutionMode.SHELL_COMMAND,
            payload = "vssadmin list shadows",
            description = "Comprueba instantáneas Volume Shadow Copy disponibles para recuperación.",
            requiresAdminHint = true,
            isBuiltIn = true
        )
    )
}
