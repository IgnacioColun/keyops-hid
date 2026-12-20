# GhostKey HID — Terminal de Emergencia, Teclado Hacker & Touchpad USB/BT

**GhostKey** convierte tu teléfono Android (9.0+) en un **teclado físico y touchpad HID programable** diseñado para formatear PCs, entrar a BIOS/UEFI, reparar arranques WinRE, saltar OOBE de Windows 11 y administrar sistemas Linux/Windows.

---

## Descarga Directa (APK)

- **Última APK (enlace directo permanente)**: https://github.com/IgnacioColun/keyops-hid/releases/latest/download/GhostKey-latest-release.apk
- **Todas las versiones**: https://github.com/IgnacioColun/keyops-hid/releases

> En tu teléfono Android, abre el enlace directo, descarga `GhostKey-latest-release.apk` e instala habilitando *"Instalar apps desconocidas"* si Android lo solicita. Al abrir la app por primera vez te pedirá los permisos necesarios automáticamente.

---

## Modos USB y Bluetooth (Prioridad USB)

GhostKey prioriza **USB automáticamente** al abrirse si detecta cable/gadget listo:

| Modo | Requisitos | BIOS / Formateo PC | Características |
| :--- | :--- | :--- | :--- |
| **USB Gadget (`/dev/hidg0` + `/dev/hidg1`)** | Teléfono con **Root + Kernel HID** | **Sí** (cable USB directo) | Teclado Boot + Mouse USB nativo en BIOS, Windows Setup, WinRE, GRUB |
| **USB-OTG Bridge (`CH9329` / `RP2040`)** | **Sin root** (cable USB-OTG + módulo CH9329 o RP2040/ESP32-S3) | **Sí** (hardware USB HID real) | Autodetecta al enchufar el OTG; teclado + mouse en cualquier PC/BIOS sin root |
| **Bluetooth HID (`BluetoothHidDevice`)** | **Sin root** (Android 9+) | No en BIOS tradicional | Combo Teclado + Touchpad Bluetooth nativo para Windows/Linux/macOS |
| **Simulador (`SIM`)** | Ninguno | Dry-Run | Prueba comandos, teclas y macros en pantalla sin conectar ningún PC |

---

## Qué Puedes Hacer Frente a un PC Recién Formateado

- **Teclado Hacker Completo + Touchpad HID**:
  - Modificadores con retención: `CTRL`, `ALT`, `SHIFT`, `WIN`, `ALTGR`
  - Capas: `QWERTY`, símbolos `!@#`, teclas `F1-F12` + combos (`SHIFT+F10`, `WIN+R`, `CTRL+ALT+DEL`), **`MOUSE` (Touchpad táctil + clic izq/der + scroll)** y pad **`MACROS`**
- **Pegar del Teléfono al PC (`CLIP`)**: Copia contraseñas largas, claves Wi-Fi, claves BitLocker o comandos en tu teléfono y pulsa `CLIP` para escribirlos automáticamente en el PC.
- **Toolkit de Formateo & Rescate Precargado**:
  - Bypass TPM / RAM / SecureBoot en el instalador de Windows 11 (`LabConfig`)
  - OOBE `bypassnro` y `ms-cxh:localonly` para crear cuenta local sin internet
  - `diskpart` listar discos/volúmenes, `bootrec` WinRE, `DISM + SFC`
  - Post-formateo Windows 11 (mostrar extensiones, menú clásico, plan máximo rendimiento, instalación silenciosa con `winget`)
  - Redes & Auditoría (reset TCP/IP, perfiles Wi-Fi y claves guardadas, puertos en escucha, clave OEM BIOS MSDM, `slmgr /dlv`, Linux `journalctl` / `SysRq REISUB`)
- **Multi-Keymap (`ES-LA`, `ES-ES`, `EN-US`)** y **Temas (`Verde`, `Cian`, `Ámbar`) sobre fondo negro y letras blancas**.

---

## Firmware Puente Opcional (USB-OTG sin Root)

En [`extras/rp2040_hid_bridge/keyops_bridge.ino`](extras/rp2040_hid_bridge/keyops_bridge.ino) se incluye el firmware para **RP2040 / Arduino Pro Micro / ESP32-S3** con soporte de **Teclado + Mouse HID**, o puedes usar cualquier adaptador económico **CH9329**.
