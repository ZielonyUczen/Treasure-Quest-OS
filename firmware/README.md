# Treasure Quest Embedded OS — P6 integrated alpha

Target: Waveshare ESP32-S3-Touch-LCD-3.49B, ESP32-S3R8, 16 MiB flash, 8 MiB octal PSRAM.
ESP-IDF v5.4.3; standalone C firmware, separate from Android Gradle project.
The default UNKNOWN profile remains USB-serial only. P5.2 adds explicitly selected V1/V2 LCD and touch bring-up. The selected V1/V2 profile includes the LVGL launcher, Wi-Fi companion and virtual chest. No local codec audio, PMIC, SD, IMU, BLE or physical chest driver. See P5.3-P6-INTEGRATION.md. No GNSS receiver assumed. Android remains the navigation authority. Core state model is a foundation, not a running game or security boundary.

## Board revision — required before P5.2
The manufacturer changed LCD reset/TE and backlight/expander interrupt assignments between V1 and V2. Rev1.1 silkscreen or V2 sticker indicates V2. Do not select GPIOs by guesswork. The firmware does not drive those GPIOs. References:
- https://docs.waveshare.com/ESP32-S3-Touch-LCD-3.49
- https://github.com/waveshareteam/ESP32-S3-Touch-LCD-3.49/tree/main/Examples
- https://github.com/waveshareteam/ESP32-S3-Touch-LCD-3.49-V2

## Build (ESP-IDF terminal, Windows or Linux)
From repository root:
    cd firmware
    idf.py set-target esp32s3
    idf.py build
Use ESP-IDF 5.4.3. CI builds separately and publishes bootloader, partition table, application, flash_args and flasher_args.json. These binaries are not an APK. Factory slot 4 MiB; reserve two 4 MiB OTA slots, 2 MiB data partition. OTA and filesystem not implemented. USB Serial/JTAG console. DIO 40 MHz flash for bring-up; 80 MHz octal PSRAM. Validate actual flash/PSRAM at boot.

## Hardware acceptance (not performed)
Before flashing: identify exact board revision, verify USB data cable, back up existing 16 MiB flash using esptool and preserve vendor recovery image. Do not flash if chip/flash size differs or if secure boot/flash encryption is enabled until recovery plan is reviewed. Do not erase all flash; flash changes partition table and can overwrite old data. Only after backup and review use idf.py -p COMx flash monitor from configured ESP-IDF environment (replace COMx with actual port). Never guess port or revision.
Expected logs: P5.2 banner, 2 CPU cores, 16777216 flash, approximately 8388608 PSRAM, UNKNOWN board warning and heartbeat every 10 seconds. Confirm no boot loop and stable internal/PSRAM heap. LCD shows the launcher only on the matching V1/V2 profile. Use the P5.2 build first for the color/touch test.
P5.2: see P5.2-DISPLAY.md. P5.3–P6: see P5.3-P6-INTEGRATION.md.
