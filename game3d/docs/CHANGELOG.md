# Changelog — Treasure Quest 3D

## 0.1 (17.12.2026)
- G3D-00: audyt repo/gałęzi/commit, instalacja Godot 4.8 i Blender 5.3.1, dokumentacja.
- G3D-01: weryfikacja prototypu headless (main scene exit 0) i UI smoke.
- G3D-02 (częściowa): kamera z raycastem (wykluczony gracz) i animacja awatara (obrót/bobanie) w `world.gd`.
- G3D-04b: loading, wybór 6 światów, menu → wybór → loading; `flow_smoke` PASS.
- G3D-03 (częściowa): schemat scenariusza i walidacja (`scenario_schema.gd`); `world.gd` używa schematu do markerów/pytań/odpowiedzi i HUD; `schema_smoke` PASS; bridge Android OPEN.
- G3D-04 (częściowy): design system (tokeny/theme/komponenty), main menu (8 przycisków), smoke test, README/docs.
- Menu otwiera loading/world selection; gra renderuje WORLD-01, a G3D-02 zmienia `world.gd` (kamera/avatar).

## Planowane
- G3D-02/03/04 pozostałe ekrany; G3D-05 świat; testy/exporty.
