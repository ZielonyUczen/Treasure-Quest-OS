# Treasure Quest 3D — Lost Kingdom (G3D-01)
Experimental virtual-only Godot 4.x slice. Existing Android app, Gradle, firmware, saves, GPS/QR gates, Studio and hardware are untouched. No release signing. No external assets.

## Start
Install a stable Godot 4.x editor, import game3d/project.godot, then F6 (main.tscn selected) or F5.
Desktop: WASD/arrows, E to interact. On-screen controls are a first single-touch prototype, not a certified Android build.
Explore the forest, follow the distance indicator, answer three riddles in order and interact with the virtual chest. Incorrect answers do not award a key. Restarting resets the demo.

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
