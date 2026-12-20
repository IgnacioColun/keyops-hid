package dev.keyops.hid

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.keyops.hid.ui.KeyOpsViewModel
import dev.keyops.hid.ui.screens.KeyOpsRootScreen
import dev.keyops.hid.ui.theme.KeyOpsTerminalTheme

class MainActivity : ComponentActivity() {

    private val viewModel: KeyOpsViewModel by viewModels()

    private val btPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        if (allGranted) {
            viewModel.onBluetoothPermissionsGranted()
        } else {
            viewModel.logWarning("PERMISOS", "Algunos permisos fueron omitidos; puedes activarlos en [HID] o Ajustes.")
        }
    }

    private val discoverableLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshHardwareProbes()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.refreshHardwareProbes()

        val prefs = getSharedPreferences("ghostkey_boot", MODE_PRIVATE)
        if (!prefs.getBoolean("initial_perms_requested", false)) {
            prefs.edit().putBoolean("initial_perms_requested", true).apply()
            requestAllMissingPermissions(silentIfEmpty = true)
        }

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            KeyOpsTerminalTheme(mode = themeMode) {
                KeyOpsRootScreen(
                    viewModel = viewModel,
                    onRequestBluetoothPermissions = { requestAllMissingPermissions(silentIfEmpty = false) },
                    onMakeBluetoothDiscoverable = ::makeBluetoothDiscoverable,
                    onOpenAppSettings = ::openAppPermissionSettings
                )
            }
        }
    }

    private fun requestAllMissingPermissions(silentIfEmpty: Boolean) {
        val needed = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_ADVERTISE)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (needed.isEmpty()) {
            if (!silentIfEmpty) viewModel.onBluetoothPermissionsGranted()
        } else {
            btPermissionLauncher.launch(needed.toTypedArray())
        }
    }

    private fun makeBluetoothDiscoverable() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val hasAdv = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_ADVERTISE
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasAdv) {
                requestAllMissingPermissions(silentIfEmpty = false)
                return
            }
        }
        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 180)
        }
        runCatching {
            discoverableLauncher.launch(intent)
        }.onFailure {
            viewModel.logWarning("BT-HID", "No se pudo abrir modo visible Bluetooth: ${it.message}")
        }
    }

    private fun openAppPermissionSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        runCatching { startActivity(intent) }
    }
}
