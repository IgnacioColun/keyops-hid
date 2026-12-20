/*
 * KeyOps HID - Companion USB-Serial-to-HID Bridge Firmware
 * Target: Arduino Leonardo / Pro Micro (ATmega32U4), RP2040 (earlephilhower core), or ESP32-S3
 *
 * Wiring / Setup:
 *   Phone (USB-OTG) <--[USB Serial / UART]--> Bridge MCU <--[Native USB HID]--> Target PC / BIOS / WinRE
 *
 * Protocol (115200 baud, 8N1):
 *   H:<MOD_HEX>,<KEYCODE_HEX>\n
 *   Example:
 *     H:02,43\n  -> Press Left Shift + F10
 *     H:00,00\n  -> Release all keys
 */

#include <HID.h>

static const uint8_t KEYBOARD_REPORT_DESC[] PROGMEM = {
    0x05, 0x01, 0x09, 0x06, 0xA1, 0x01,
    0x85, 0x02, // Report ID 2 (safe alongside Arduino HID)
    0x05, 0x07, 0x19, 0xE0, 0x29, 0xE7, 0x15, 0x00, 0x25, 0x01,
    0x75, 0x01, 0x95, 0x08, 0x81, 0x02,
    0x95, 0x01, 0x75, 0x08, 0x81, 0x01,
    0x95, 0x06, 0x75, 0x08, 0x15, 0x00, 0x25, 0x65,
    0x05, 0x07, 0x19, 0x00, 0x29, 0x65, 0x81, 0x00,
    0xC0
};

String rxLine = "";

void setup() {
    static HIDSubDescriptor node(KEYBOARD_REPORT_DESC, sizeof(KEYBOARD_REPORT_DESC));
    HID().AppendDescriptor(&node);
    Serial.begin(115200);
}

void sendRawBootReport(uint8_t mod, uint8_t key) {
    uint8_t report[8] = { mod, 0x00, key, 0x00, 0x00, 0x00, 0x00, 0x00 };
    HID().SendReport(2, report, sizeof(report));
}

void loop() {
    while (Serial.available() > 0) {
        char c = (char)Serial.read();
        if (c == '\n') {
            rxLine.trim();
            if (rxLine.startsWith("H:") && rxLine.length() >= 7) {
                int comma = rxLine.indexOf(',');
                if (comma > 2) {
                    uint8_t mod = (uint8_t)strtoul(rxLine.substring(2, comma).c_str(), nullptr, 16);
                    uint8_t key = (uint8_t)strtoul(rxLine.substring(comma + 1).c_str(), nullptr, 16);
                    sendRawBootReport(mod, key);
                }
            }
            rxLine = "";
        } else if (c != '\r') {
            rxLine += c;
        }
    }
}
