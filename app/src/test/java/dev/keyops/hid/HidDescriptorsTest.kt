package dev.keyops.hid

import dev.keyops.hid.hid.HidDescriptors
import dev.keyops.hid.hid.HidKeyCodes
import dev.keyops.hid.hid.UsbSerialBridgeTransport
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class HidDescriptorsTest {

    @Test
    fun `USB and Bluetooth descriptors match expected standard Boot Keyboard sizes`() {
        assertEquals(63, HidDescriptors.USB_BOOT_KEYBOARD_DESCRIPTOR.size)
        assertEquals(65, HidDescriptors.BLUETOOTH_KEYBOARD_DESCRIPTOR.size)
        assertEquals(0xC0.toByte(), HidDescriptors.USB_BOOT_KEYBOARD_DESCRIPTOR.last())
        assertEquals(0xC0.toByte(), HidDescriptors.BLUETOOTH_KEYBOARD_DESCRIPTOR.last())
    }

    @Test
    fun `CH9329 frame sets header, 8-byte HID payload, and checksum byte`() {
        val report = HidDescriptors.buildKeyboardReport(HidKeyCodes.MOD_LCTRL, HidKeyCodes.KEY_C)
        val frame = UsbSerialBridgeTransport.buildCh9329KeyboardFrame(report)

        assertEquals(14, frame.size)
        assertEquals(0x57.toByte(), frame[0])
        assertEquals(0xAB.toByte(), frame[1])
        assertEquals(0x00.toByte(), frame[2])
        assertEquals(0x02.toByte(), frame[3])
        assertEquals(0x08.toByte(), frame[4])
        assertEquals(HidKeyCodes.MOD_LCTRL.toByte(), frame[5])
        assertEquals(HidKeyCodes.KEY_C.toByte(), frame[7])

        val expectedSum = (0 until 13).sumOf { frame[it].toInt() and 0xFF } and 0xFF
        assertEquals(expectedSum.toByte(), frame[13])
    }

    @Test
    fun `KeyOps CDC serial line formats modifier and keycode in hex`() {
        val report = HidDescriptors.buildKeyboardReport(HidKeyCodes.MOD_LSHIFT, HidKeyCodes.KEY_F10)
        val line = UsbSerialBridgeTransport.buildKeyOpsCdcLine(report)
        assertArrayEquals("H:02,43\n".toByteArray(Charsets.US_ASCII), line)
    }
}
