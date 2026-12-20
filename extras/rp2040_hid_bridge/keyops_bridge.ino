/*
 * GhostKey HID - Companion USB-Serial-to-HID Bridge Firmware (Keyboard + Mouse)
 * Target: Arduino Leonardo / Pro Micro (ATmega32U4), RP2040 (earlephilhower core), or ESP32-S3
 *
 * Wiring / Setup:
 *   Phone (USB-OTG) <--[USB Serial / UART]--> Bridge MCU <--[Native USB HID]--> Target PC / BIOS / WinRE
 *
 * Protocol (115200 baud, 8N1):
 *   H:<MOD_HEX>,<KEYCODE_HEX>\n      -> Keyboard boot report (e.g. H:02,43\n for Shift+F10, H:00,00\n release)
 *   M:<BTN>,<DX>,<DY>,<WHEEL>\n      -> Relative mouse + wheel report (e.g. M:0,12,-8,0\n)
 */

#include <HID.h>

static const uint8_t COMBO_REPORT_DESC[] PROGMEM = {
    // Report ID 2: Boot Keyboard (8 bytes)
    0x05, 0x01, 0x09, 0x06, 0xA1, 0x01,
    0x85, 0x02,
    0x05, 0x07, 0x19, 0xE0, 0x29, 0xE7, 0x15, 0x00, 0x25, 0x01,
    0x75, 0x01, 0x95, 0x08, 0x81, 0x02,
    0x95, 0x01, 0x75, 0x08, 0x81, 0x01,
    0x95, 0x06, 0x75, 0x08, 0x15, 0x00, 0x25, 0x65,
    0x05, 0x07, 0x19, 0x00, 0x29, 0x65, 0x81, 0x00,
    0xC0,
    // Report ID 3: Relative Mouse + Wheel (4 bytes)
    0x05, 0x01, 0x09, 0x02, 0xA1, 0x01,
    0x85, 0x03,
    0x09, 0x01, 0xA1, 0x00,
    0x05, 0x09, 0x19, 0x01, 0x29, 0x03, 0x15, 0x00, 0x25, 0x01,
    0x95, 0x03, 0x75, 0x01, 0x81, 0x02,
    0x95, 0x01, 0x75, 0x05, 0x81, 0x01,
    0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38,
    0x15, 0x81, 0x25, 0x7F, 0x75, 0x08, 0x95, 0x03, 0x81, 0x06,
    0xC0, 0xC0
};

String rxLine = "";

void setup() {
    static HIDSubDescriptor node(COMBO_REPORT_DESC, sizeof(COMBO_REPORT_DESC));
    HID().AppendDescriptor(&node);
    Serial.begin(115200);
}

void sendKeyboard(uint8_t mod, uint8_t key) {
    uint8_t report[8] = { mod, 0x00, key, 0x00, 0x00, 0x00, 0x00, 0x00 };
    HID().SendReport(2, report, sizeof(report));
}

void sendMouse(uint8_t btn, int8_t dx, int8_t dy, int8_t wheel) {
    uint8_t report[4] = { (uint8_t)(btn & 0x07), (uint8_t)dx, (uint8_t)dy, (uint8_t)wheel };
    HID().SendReport(3, report, sizeof(report));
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
                    sendKeyboard(mod, key);
                }
            } else if (rxLine.startsWith("M:")) {
                int c1 = rxLine.indexOf(',');
                int c2 = rxLine.indexOf(',', c1 + 1);
                int c3 = rxLine.indexOf(',', c2 + 1);
                if (c1 > 1 && c2 > c1 && c3 > c2) {
                    uint8_t btn = (uint8_t)rxLine.substring(2, c1).toInt();
                    int8_t dx = (int8_t)rxLine.substring(c1 + 1, c2).toInt();
                    int8_t dy = (int8_t)rxLine.substring(c2 + 1, c3).toInt();
                    int8_t wh = (int8_t)rxLine.substring(c3 + 1).toInt();
                    sendMouse(btn, dx, dy, wh);
                }
            }
            rxLine = "";
        } else if (c != '\r') {
            rxLine += c;
        }
    }
}
