# KeyOps HID — Terminal de Emergencia & Inyector de Comandos (USB / Bluetooth)

**KeyOps HID** convierte un teléfono Android (9.0+) en un **teclado físico HID programable** diseñado para técnicos de soporte, administradores de sistemas e ingenieros de campo.

Conecta el teléfono al equipo objetivo por **Bluetooth HID** o **USB**, selecciona un comando o macro de tu biblioteca y la app lo escribe automáticamente a máxima velocidad en pantallas de **Windows OOBE, BIOS/UEFI, WinRE (CMD), PowerShell o consola Linux**.

---

## Descargar e Instalar la APK desde GitHub

1. Ve a la pestaña **[Releases](../../releases)** de este repositorio.
2. Descarga `KeyOps-HID-vX.Y.Z-release.apk` directamente desde tu teléfono Android.
3. Abre el archivo APK y habilita *"Instalar aplicaciones desconocidas"* si Android lo solicita.

> Cada push a `main` también genera APKs de prueba en **Actions → Artifacts**, y cada tag `v*` (por ejemplo `v1.0.0`, `v1.1.0`) publica automáticamente una nueva **GitHub Release** con su APK versionada.

---

## Modos de Conexión HID Soportados

| Transporte | Requisitos en el Teléfono | ¿Funciona en BIOS / WinRE? | Uso Recomendado |
| :--- | :--- | :--- | :--- |
| **Bluetooth HID (`BluetoothHidDevice`)** | **Sin root** (Android 9+) | No (salvo BIOS con BT nativo) | Windows ya iniciado, servidores Linux con BT, laptops emparejadas |
| **USB Gadget (`/dev/hidg0`)** | **Root + Kernel HID** (`CONFIG_USB_CONFIGFS_F_HID`) | **Sí** (cable USB directo) | BIOS/UEFI, OOBE, WinRE, GRUB en teléfonos rooteados (NetHunter / Magisk HID) |
| **USB-OTG Serial Bridge (`CH9329` / `RP2040`)** | **Sin root** (cable USB-OTG + adaptador CH9329 o RP2040/ESP32-S3) | **Sí** (hardware USB HID real) | Cualquier teléfono estándar sin root frente a BIOS/UEFI/OOBE |
| **Simulador Local (`SIM`)** | Ninguno | Dry-Run | Verificar macros, keymaps y tramas hexadecimales antes de inyectar |

---

## Arquitectura Técnica

- **Stack**: Kotlin, Jetpack Compose + Material 3, Coroutines, Kotlinx Serialization.
- **Descriptores Boot Keyboard HID 1.11**: Reportes de 8 bytes estándar (`6-key rollover` + máscara de modificadores `Ctrl/Shift/Alt/GUI/AltGr` + lectura de LEDs `CapsLock/NumLock`).
- **Motor Multi-Keymap (`KeyboardLayoutEngine`)**: Traducción exacta de códigos de escaneo USB HID según el idioma configurado en el PC objetivo:
  - `EN-US` (English QWERTY)
  - `ES-LA` (Español Latinoamérica — maneja `AltGr+'` para `\`, `AltGr+Q` para `@`, vocales acentuadas, etc.)
  - `ES-ES` (Español España — maneja `AltGr+º` para `\`, `AltGr+2` para `@`, teclas muertas)
- **Interfaz Terminal Hacker Adaptativa**:
  - **3 Temas cambiables en vivo**: `Verde Matrix`, `Cian Cyber`, `Ámbar Retro`.
  - **Modo Vertical (Portrait)**: Navegación de 4 módulos (`COMANDOS`, `TERMINAL TTY`, `ENLACE HID`, `CONSOLA IO`) + barra de telemetría inferior.
  - **Modo Horizontal (Landscape)**: Estación **Dual-Pane** con la biblioteca/configuración a la izquierda y el inspector de código + monitor TTY en vivo + prompt instantáneo + teclas de emergencia a la derecha.
- **Kill-Switch de Emergencia (`ABORTAR`)**: Cancela inmediatamente la inyección en curso y transmite un paquete HID `0x00` de liberación para evitar teclas trabadas.

---

## Sintaxis de Macros (Compatible con DuckyScript)

En el modo `MACRO`, puedes escribir secuencias automatizadas línea por línea:

```text
REM Abrir CMD en pantalla OOBE de Windows 11 y activar cuenta local
SHIFT F10
DELAY 900
STRINGLN oobe\bypassnro
```

Directivas disponibles:
- `REM ...` o `# ...` — Comentario.
- `DELAY <ms>` / `DEFAULT_DELAY <ms>` — Pausas en milisegundos.
- `STRING <texto>` / `STRINGLN <texto>` — Escribe texto (con o sin `Enter` final).
- Combos y teclas especiales: `SHIFT F10`, `GUI r`, `CTRL+ALT+DELETE`, `CTRL+SHIFT+ESC`, `CTRL+SHIFT+ENTER`, `ALT+F4`, `ALT+PRINTSCREEN r`, `F1`..`F12`, `ENTER`, `TAB`, `ESC`, `UP`/`DOWN`/`LEFT`/`RIGHT`.
- `REPEAT <n>` — Repite la instrucción anterior `n` veces (ideal para ráfagas `F2`/`DEL` en arranque BIOS).

---

## Firmware Puente Opcional (Sin Root para BIOS)

Si tu teléfono no tiene root y deseas inyectar teclas por cable en BIOS/UEFI/OOBE, en [`extras/rp2040_hid_bridge/keyops_bridge.ino`](extras/rp2040_hid_bridge/keyops_bridge.ino) se incluye el sketch para **RP2040 / Arduino Pro Micro / ESP32-S3**, o bien puedes conectar un módulo económico **CH9329** por USB-OTG.

---

## Compilación Local & Publicación de Versiones

```bash
# Ejecutar pruebas unitarias
./gradlew testDebugUnitTest

# Compilar APKs Debug y Release
./gradlew assembleDebug assembleRelease
```

Para liberar una nueva versión descargable desde GitHub Releases:

```bash
git tag v1.0.1
git push origin v1.0.1
```

> **Nota de firma de APK (Opcional)**: Por defecto, el workflow firma la APK de release con clave debug para que puedas descargarla e instalarla inmediatamente. Si deseas mantener la misma firma entre todas las versiones futuras sin desinstalar la app, agrega en **Settings → Secrets and variables → Actions** los secretos `ANDROID_KEYSTORE_B64`, `ANDROID_KEYSTORE_PASS`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PASS`.
