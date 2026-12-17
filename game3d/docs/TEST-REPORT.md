# Test Report — Treasure Quest 3D

Data: 17.12.2026 · Środowisko: Windows 11, Godot 4.8 stable (6b1d9928d), Blender 5.3.1.

## Wyniki
| Test | Komenda | Wynik |
|---|---|---|
| Parse/start main scene | `godot --headless --path game3d --quit` | PASS (exit 0) |
| UI smoke design system + menu | `godot --headless --path game3d --script res://tests/ui_smoke.gd` | PASS (`UI_SMOKE_OK buttons=8 title=TREASURE QUEST 3D`, exit 0) |
| G3D-02 camera/avatar parse/start | `godot --headless --path game3d --quit` | PASS (exit 0; bez pomiaru wizualnego) |
| Flow menu → world → loading | `godot --headless --path game3d --script res://tests/flow_smoke.gd` | PASS (`FLOW_SMOKE_OK ... menu_wire=1`, exit 0) |
| Scenario schema validation | `godot --headless --path game3d --script res://tests/schema_smoke.gd` | PASS (`SCHEMA_SMOKE_OK prototype=1 rejected=1`, exit 0) |
| G3D-03 schema integration (world parse/start) | `godot --headless --path game3d --quit` | PASS (exit 0; bez pomiaru wizualnego) |
| Import/parse UI scripts | `--headless --script` | PASS po poprawie typów (`find_children`) |

## Ograniczenia
- Brak screenshotu/manual visual QA (brak display capture/QA).
- Brak testu Android exportu/touch i bridge Godot/Android.
- Brak pomiaru FPS/mem/draw calls.
- Brak testu zapisu/GPS/audio (niezaimplementowane).

## Następne
Screenshot/manual QA na desktopie i Androidzie; test interakcji (ruch, zagadki, skrzynia); export debug Android; pomiar wydajności. Bez deklaracji 1.0 bez dowodów.
