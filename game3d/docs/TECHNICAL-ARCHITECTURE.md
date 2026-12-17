# Technical Architecture — Treasure Quest 3D

Wersja: 0.1 (G3D-00)

## Silnik
Godot 4.8 stable (installed 17.12.2026), renderer Compatibility (mobile), GDScript. Projekt: `game3d/project.godot`, main `main.tscn` → `world.gd`.

## Struktura
`game3d/` z `core/`, `scenes/`, `worlds/`, `characters/`, `gameplay/`, `quests/`, `inventory/`, `ui/`, `ui/components/`, `ui/screens/`, `ui/themes/`, `assets/`, `shaders/`, `studio/`, `gps/`, `persistence/`, `localization/`, `tests/`, `tools/`, `docs/`, `exports/`. Obecnie istnieją `ui/`, `tests/`, `docs/` i prototyp `world.gd`.

## Granice danych
Wirtualny prototyp nie modyfikuje postępu GPS, nie zatwierdza QR i nie aktywuje urządzeń. Android pozostaje autorytatorem misji terenowych; przyszły bridge Godot/Android musi być jednokierunkowy i walidowany. Zapis wirtualny osobny, z migracją i testami.

## Wydajność
Compatibility renderer, cel 30 FPS słabszy Android / 60 FPS odpowiedni, LOD/frustum/occlusion po pomiarach, texture compression, instancing, async loading. Wyniki tylko z pomiarów.

## CI
Godot headless: import/parse, `--quit` main scene, smoke test UI. Przyszłe: export Android debug, Windows, regresje, screenshoty, performance. Bez wyłączania testów.
