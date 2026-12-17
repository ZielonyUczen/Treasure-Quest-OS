# Progress — Treasure Quest 3D

Data: 17.12.2026

## Zrobione
- G3D-00: audyt repo i gałęzi `p9/agent-3d-prototype` (`6ec35c3`); Godot 4.8 stable i Blender 5.3.1 zainstalowane.
- G3D-01: headless start głównej sceny (exit 0); UI smoke PASS (8 przycisków, tytuł).
- G3D-02 (częściowy): kamera z raycastem i wykluczeniem gracza + obrót/bobanie awatara w `world.gd`.
- G3D-04 (częściowy): `ui/design_system.gd` (tokeny, theme, button/title/body), `ui/main_menu.tscn`/`.gd` (8 przycisków, 7 aktywnych + wyjście), `tests/ui_smoke.gd`.
- G3D-04b: loading screen, wybór 6 światów, podłączenie menu → wybór → loading; `tests/flow_smoke.gd` PASS (`menu_wire=1`).
- G3D-03 (częściowy): `core/scenario_schema.gd` (prototyp JSON-safe + walidacja), `world.gd` używa schematu (markery/pytania/odpowiedzi) i pokazuje `WORLD01` w HUD; `tests/schema_smoke.gd` PASS; bridge Android OPEN.

## Niezrobione
- G3D-02 pełny controller/kamera/animacje/sterowanie mobilne.
- G3D-03 silnik misji/backend danych i zapis.
- G3D-04 pozostałe ekrany; wiring menu → gry.
- G3D-05 Enchanted Forest; G3D-06 buildy; G3D-07 GPS; G3D-08 multiplayer; G3D-09 studio; G3D-10+ światy/testy/release.
- Visual QA/Android/performance (brak pomiaru i display capture).

## Następny krok
Dokończyć G3D-02 (kamera/controller) i G3D-04 (loading/world selection), potem testy headless i QA wizualny. Bez deklaracji FPS/1.0 bez pomiarów.
