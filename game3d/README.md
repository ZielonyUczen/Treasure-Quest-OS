# Treasure Quest 3D · Expedition 1.7.0

[Aktualna instrukcja, zapis i dane mapy REDACTED](HARP.md). Poniżej znajduje się opis wcześniejszej wersji.

# Android 3D

Aktualny stan opisuje [integracja Androida](INTEGRATION.md). Poniżej zachowano historyczny opis samodzielnego prototypu sprzed scalenia.

# Treasure Quest 3D — Lost Kingdom (G3D-01)
Experimental virtual-only Godot 4.x slice. Existing Android app, Gradle, firmware, saves, GPS/QR gates, Studio and hardware are untouched. No release signing. No external assets.

## Current status (17.12.2026)
- G3D-00: repo/branch `p9/agent-3d-prototype` (`6ec35c3`) audited; Godot 4.8 stable and Blender 5.3.1 installed.
- G3D-01: headless main scene PASS (`--headless --path game3d --quit`, exit 0); UI smoke PASS (`buttons=8`, title `TREASURE QUEST 3D`).
- G3D-04 partial: `ui/design_system.gd` (tokens/theme/button/title/body), `ui/main_menu.tscn`/`.gd` (8 buttons; 7 active/exit, others locked with tooltips), `tests/ui_smoke.gd`.
- G3D-04b: loading screen, 6-world selection, menu → world → loading flow; `tests/flow_smoke.gd` PASS (`menu_wire=1`).
- G3D-03 partial: `core/scenario_schema.gd` (JSON-safe prototype + validation); `world.gd` loads/validates it and shows `WORLD01` in HUD; `tests/schema_smoke.gd` PASS (Android bridge still OPEN).
- G3D-02 partial: collision-aware camera (raycast, player excluded) and avatar rotation/bob in `world.gd`; headless start still PASS.
- Visual QA, Android export, movement/collision, performance: OPEN (no screenshot/device measurement yet).
- Docs in `game3d/docs/`: GAME-DESIGN-DOCUMENT, ART-DIRECTION, UI-DESIGN-SYSTEM, TECHNICAL-ARCHITECTURE, MASTER-ROADMAP, MASTER-CHECKLIST, AGENT-TASKS, PROGRESS, ASSET-LICENSES, TEST-REPORT, KNOWN-ISSUES, CHANGELOG.

## Start
Install a stable Godot 4.x editor, import game3d/project.godot, then F6 (main.tscn selected) or F5.
Desktop: WASD/arrows, E to interact. On-screen controls are a first single-touch prototype, not a certified Android build.
Explore the forest, follow the distance indicator, answer three riddles in order and interact with the virtual chest. Incorrect answers do not award a key. Restarting resets the demo.

## Tests
```
godot --headless --path game3d --quit
godot --headless --path game3d --script res://tests/ui_smoke.gd
godot --headless --path game3d --script res://tests/flow_smoke.gd
godot --headless --path game3d --script res://tests/schema_smoke.gd
```
Expected: exit 0, `UI_SMOKE_OK buttons=8 ...`, `FLOW_SMOKE_OK ... menu_wire=1`, `SCHEMA_SMOKE_OK prototype=1 rejected=1`.

## QA gates (OPEN)
- Godot editor import and headless parse/start, manual screenshot, movement and collision.
- Verify incorrect answers do not progress, distant interactions fail, ordered 3 keys and virtual ending.
- Test on an actual Android phone, touch controls, frame timing, pause/resume and screen aspect.
- Run existing CI on the integrated commit; do not disable checks or claim physical acceptance.
- Next: architecture spike for an Android host / Godot renderer bridge. Android remains sole gameplay authority in field mode. The local prototype state is separate, never imported into real progress or hardware.
- Schema 1.0 demo pixels / WGS84 stay unchanged. Propose versioned virtual 3D coordinates only with backwards-compatible validation and migration tests.
- Deferred P8/P10/P13/P14 remain deferred. No stable claim or firmware modifications.

## Planned work
G3D-02 Character and camera, animation, accessibility and robust mobile controls.
G3D-03 Shared virtual scenario schema and validated Android bridge.
G3D-04 Inventory/HUD, quests, dialogue and virtual save migration.
G3D-05 Original low-poly world content and Studio preview.
G3D-06 Android debug export, CI, regression, performance and privacy.
G3D-07 Field/GPS view only with existing authority and owner review; hardware remains deferred.
