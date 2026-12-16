# P6.1 — Smart Treasure Chest Controller / simulation only

Independent ESP-IDF 5.4.3 project targeting generic ESP32-C3. The C3 is a provisional engineering choice; exact module, flash size, boot method and pinout are not confirmed. Do not flash until those are verified and original firmware is backed up. No GPIO output, sensor wiring, motor/servo driver, network or physical opening is implemented.

The portable state machine uses IDLE, LOCKED, AUTHORIZED, SIM_OPENING, OPEN and FAULT. A fresh one-time challenge, independently verified authorization and a new local confirmation are needed before a simulated output. Timeout, obstruction, contradictory sensors, lost connection while opening, or clock reversal stop the simulated output. Manual release cancels the simulated action; real mechanical release must be independent of electronics. Reset discards authorization. The 10 s authorization window and 1.5 s simulated output watchdog are test values, NOT actuator settings.

ESP32 boot runs a local HMAC-SHA256 self-test with an ephemeral demo key. Both signer and verifier are on one device; this is not actual pairing or authorization from Android. P6.2 must design provisioned keys, random challenge per boot/transaction, authenticated organizer messages, replay protection and transport. The existing display snapshot must not be used to authorize physical movement.

Native tests: cc -std=c11 -Wall -Wextra -Werror -Icomponents/chest_core/include components/chest_core/chest_core.c tests/test_chest.c -o chest-test && ./chest-test
Firmware build: ESP-IDF terminal, cd chest, idf.py set-target esp32c3, idf.py build.
No upload or physical test performed by CI. For bench use see firmware/P6-PHYSICAL-CHEST.md.

Hardware design gate: choose exact MCU, actuator datasheet, supply, rated protected driver, current limit, lid switches and independent manual release before assigning GPIO or testing any actuator. Prefer low-force and non-entrapment construction, no automatic closing. Never power actuator directly from MCU pins.
