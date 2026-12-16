# Treasure Quest OS — Pixel Adventure

**Stan: P7 Stable Signed Alpha / P9 Pixel Adventure (aktywny). P8, P10, P13 i P14 odłożone decyzją właściciela.** Aktualizacja 16.12.2026.

System przygodowej gry Android, lokalnego Adventure Studio, urządzenia Waveshare ESP32-S3 oraz przyszłej inteligentnej skrzyni.

## Aktualny stan projektu

| Obszar | Stan |
|---|---|
| Android P7 | CI PASS; podpisany pakiet Alpha dostępny |
| P8 | Plan i 17 scenariuszy; użytkownik zgłosił działanie aplikacji; szczegółowe testy fizyczne niepotwierdzone |
| P9 | Pixel art, blokowy radar, tekstury, ikony i adaptacyjne menu; build/lint/regresje i emulator PASS w run 49760499492; dalsze zmiany wymagają nowego CI |
| ESP32 V1/V2 | Wcześniejszy CI PASS dla obu wariantów; sprzęt fizyczny niezweryfikowany |
| Smart Chest | CI symulacji PASS na main; brak fizycznego sterownika i mechanizmu |

[MASTER CHECKLIST — 98 wymagań](docs/MASTER-CHECKLIST.md): 72 implementacje, 17 częściowych, 9 brakujących lub niepotwierdzonych. To klasyfikacja implementacji, nie gotowość produktu.

## Uruchomienie i dokumentacja bieżąca

- [Android P7: pobranie Stable Signed Alpha i QA](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49734809108). Rozpakuj artefakt, sprawdź SHA-256 i zaufany pin certyfikatu, zabezpiecz dane przed instalacją.
- [P8 — procedura testów fizycznych](docs/P8-FIELD-VALIDATION.md) i [rejestr wyników](tests/p8-field-validation.csv).
- [P9 — plan Pixel Adventure](docs/P9-PIXEL-ADVENTURE.md).
- [ESP32: instrukcje budowy i identyfikacja rewizji](firmware/README.md), [CI V1/V2](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49710480970).
- [Smart Chest: symulacja](chest/README.md), [bramka sprzętowa](firmware/P6-PHYSICAL-CHEST.md), [CI](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49704099744).

Android wymaga JDK 17, Gradle 8.9 i SDK 35 według bieżącego [workflow](.github/workflows/android-apk.yml). [CI P9](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions?query=branch%3Ap9%2Fpixel-adventure) run 49760499492 PASS po naprawie instalacji. Kolejne zmiany wymagają nowej weryfikacji; APK debug wyłącznie do QA, bez stabilnego podpisu. Nie zmieniaj polityki podpisywania bez weryfikacji. Nie uruchamiaj fizycznego zamka na podstawie symulacji lub zwykłego statusu gry.

## Dokumentacja techniczna

- [Adventure JSON](docs/P7.A-JSON-SCHEMA.md), [silnik](docs/P7.A-ENGINE-IMPLEMENTATION.md), [Studio](docs/P7.A.6-STUDIO.md), [World UI](docs/P7.A.7-WORLD-UI.md), [QR](docs/P7.5-CAMERA-MISSIONS.md), [integracja i QA](docs/P7.A.8-INTEGRATION-TESTING.md).
- [Mapy](P4.3-MAPS.md), [GPS](P4.5-CALIBRATION.md), [multiplayer](P4.6-MULTIPLAYER.md), [audio](P4.7-AUDIO.md), [motywy](P4.8-THEMES.md), [biblioteka](P7.3-LIBRARY-AND-COMPASS.md).

Starsze dokumenty etapowe są zachowane jako historia decyzji: ich informacje o braku APK i dawnych ograniczeniach mogą być nieaktualne. Stan bieżący ustala master checklist oraz dowody CI. [Poprzedni README P8 wraz z historycznym opisem P4.1](https://github.com/ZielonyUczen/Treasure-Quest-OS/blob/ada2ed5e03284155e6b874ca2d35eb0f1198adc9/README.md). Nie usunięto źródeł, starszych gałęzi ani historii.

## Następny krok

[Aktywna roadmapa i podział zadań](docs/ACTIVE-ROADMAP.md) oraz [instrukcje dla agentów](AGENTS.md). Kolejność: P9 → P11 → P12 → P15 (programowe QA) → kandydat wydania Android. P8, P10, P13 i P14 pozostają odłożone; nie deklarować pełnego 1.0 przed spełnieniem fizycznych bramek.

## CI maintenance

Node.js 24 actions retained; Android command-line tools pinned to 12266719 after the emulator startup failure in run 49773240970. All three workflows enabled for their relevant changes on P9. No physical hardware acceptance or stable signing on P9. See [Hermes team](docs/HERMES-TEAM.md).
