# P6 — physical chest engineering gate
This milestone provides a virtual chest only, never a GPIO output. The current companion token and stage snapshot are for trusted family display and are not an authorization protocol for a physical lock.

## Hardware to determine
Separate MCU with a documented board revision, actuator/lock datasheet and rated power supply, lid position switch, manual mechanical release. Prefer a low-force mechanism that cannot trap a hand or child; do not make an airtight or lockable child-sized enclosure. Provide a manual way to open without software or power. Never leave a chest unattended in public without permission.
No pin assignments, supply voltage, transistor sizing or automatic drive duration are selected without the exact hardware. Use an appropriate protected driver and current limiting based on the actual load. Do not power an actuator from an ESP32 GPIO or logic supply.

## Planned physical state model
LOCKED -> AUTHORIZED -> LOCAL_CONFIRM -> OPENING -> OPEN -> IDLE; sensor contradiction, timeout, reset, loss of communications or unknown state -> safe stop. Never replay a physical open action automatically after reboot. Separate authenticated, fresh, one-time authorization from the organizer; local presence/confirmation; independent manual override. This is a design requirement, not an implemented physical controller.
Acceptance: test with no actuator connected, then bench with low-energy load and adult supervision, verify obstruction behavior, current, reset, timeouts, manual release and false/replayed authorization before attaching any locking mechanism.
