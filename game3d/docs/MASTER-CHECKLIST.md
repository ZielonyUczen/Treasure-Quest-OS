# Master Checklist — Treasure Quest 3D

## G3D-00 — audyt/środowisko
- [x] Sprawdzono repo, branch `p9/agent-3d-prototype`, commit `6ec35c3`
- [x] Zainstalowano Godot 4.8 stable
- [x] Sprawdzono `game3d/` (project.godot, main.tscn, world.gd, README)
- [x] Utworzono dokumentację G3D-00/01/04
- [x] Blender 5.3.1 zainstalowany (17.12.2026)
- [ ] Zatwierdzona struktura `game3d/` i granice danych

## G3D-01 — prototyp
- [x] Headless parse/start (`--quit`, exit 0)
- [x] UI smoke (8 przycisków, tytuł)
- [ ] Screenshot/manual visual (display/QA)
- [ ] Ruch/collider/zagadki na urządzeniu
- [ ] Złe odpowiedzi, odległość, 3 klucze, ending
- [ ] Android export/touch/performance

## G3D-03 — schemat scenariusza
- [x] Prototyp JSON-safe + walidacja (`schema_smoke` PASS)
- [ ] Bridge Android/Godot i autorytet trybu terenowego (OPEN)

## G3D-04 — UI
- [x] Design tokens + theme + button/title/body helpers
- [x] Main menu (8 przycisków)
- [x] Loading, wybór 6 światów, menu → world → loading (`flow_smoke` PASS)
- [ ] Character creator, HUD/inventory, journal, map, item preview, dialogue, puzzle UI, chest, completion, settings, studio 3D
- [ ] Testy responsive/touch/accessibility

## Definicja ukończenia 1.0
Grailowy świat 3D, AAA UI, sterowanie mobilne, kompletna przygoda, ekwipunek, misje, zagadki/dialogi, save/load, Windows/Android buildy, testy automatyczne/graficzne, licencje, zielone CI, brak błędów krytycznych. Pełne 1.0 hybrydowe wymaga akceptacji odłożonych etapów.
