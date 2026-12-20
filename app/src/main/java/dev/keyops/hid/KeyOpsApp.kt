package dev.keyops.hid

import android.app.Application
import dev.keyops.hid.data.ScriptRepository
import dev.keyops.hid.hid.HidCoordinator

class KeyOpsApp : Application() {

    lateinit var repository: ScriptRepository
        private set

    lateinit var coordinator: HidCoordinator
        private set

    override fun onCreate() {
        super.onCreate()
        repository = ScriptRepository(this)
        coordinator = HidCoordinator(this)

        val prefs = repository.loadPreferences()
        coordinator.setKeyboardLayout(prefs.keyboardLayout)
        coordinator.setSpeedProfile(prefs.speedProfile)
        coordinator.setHexTraceEnabled(prefs.hexTraceEnabled)
        coordinator.autoSelectUsbPriority(prefs.preferredTransport)
    }

    override fun onTerminate() {
        coordinator.usbSerialTransport.releaseReceiver()
        super.onTerminate()
    }
}
