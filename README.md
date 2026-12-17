# Treasure Quest 3D · Expedition 1.8.0

[Wersja 1.8 i plan rozwoju](game3d/HARP-1.8.md). [Zapis i dane mapy REDACTED](game3d/HARP.md). Poniżej znajduje się opis wcześniejszej wersji.

# Treasure Quest 3D · Zaginione Królestwo

Wersja integracyjna Android, 17.12.2026. Wybierz **Graj w 3D · Zaginione Królestwo** na ekranie głównym. Wirtualny las działa w Godot 4.4.1 w osobnym procesie tego samego APK. Powrót do menu kończy sesję 3D. Pozostałe tryby Androida zachowują interfejs RPG i dotychczasowe zasady GPS, QR oraz zapisu.

- Przytrzymaj strzałkę, aby iść. Przeciągnij palcem po świecie, aby obrócić kamerę. Góra minimapy wskazuje północ. Turkusowy punkt oznacza gracza, biały pierścień aktywny cel.
- Podejdź do kapliczki na odległość maksymalnie 2,5 m i wybierz **Interakcja**. Zdobądź trzy klucze, odwiedź skrzynię i wybierz powtórkę albo powrót do menu.
- Gra 3D ma jeden świat i nie zapisuje postępów. Wirtualne nagrody nie wpływają na terenową przygodę ani sprzęt. [Szczegóły integracji](game3d/INTEGRATION.md).

---

## Wcześniejszy stan przed integracją 3D

# Treasure Quest OS — Android QA candidate (P9 / P11 / P12 / P15)

**Stan:** aplikacja debug działa i jest uruchamiona na urządzeniu testowym. P9, P11, P12 i P15 są zintegrowane na gałęzi `p11p12/integration` (kod `6874744b8bcea48726612463f578b65757a2859b`, ten plik README `3e496d5`). P16 (kandydat wydania Android) czeka na decyzję o buildzie release/signing. P8, P10, P13 i P14 pozostają odłożone. Aktualizacja: 16.12.2026.

## Co jest w tej wersji

- **Android:** HUD i ekwipunek napędzane stanem silnika, typografia Pixelify Sans z launcherem, czytelny podgląd przygody w Studio (read-only, walidacja bez zapisu), wersjonowany backup/restore z atomowym zapisem, offline: pakiet MBTiles + trasy wstępnie policzone + jawny fallback linii prostej.
- **Testy runtime:** 6/6 testów instrumentowanych (2× podstawowa ścieżka, 2× Studio Espresso, 2× offline MBTiles/trasa), 128/128 testów JVM.
- **Firmware:** ESP32-S3 V1/V2 i symulacja Smart Chest (C3) — buildy CI zielone, sprzęt fizyczny nieweryfikowany.
- **Edytor/generator/export WGS84** z fazy P4 — nadal częścią repo, ale nie jest to główny cel Android QA.

## Stan i dowody

| Obszar | Stan | Dowód |
|---|---|---|
| Android P9/P11/P12/P15 | zintegrowane, CI 3/3 PASS na `6874744` | runy `49831848390`, `49831853325`, `49831858356` |
| Testy JVM | 128/128, 0 failures/errors/skipped | `app/build/test-results/testDebugUnitTest` |
| Testy instrumentowane | 6/6 OK | `app/build/outputs/androidTest-results/connected/debug` |
| Lint | 0 errors, 56 warningów (głównie istniejące) | `app/build/reports/lint-results-debug.txt` |
| Build debug | SUCCESS, APK w `app/build/outputs/apk/debug/app-debug.apk` | lokalnie i CI |
| ESP32 V1/V2 | build PASS | CI `49831853325` |
| Smart Chest C3 | symulacja PASS | CI `49831858356` |
| P8 fizyczne | NOT_RUN | brak urządzenia/protokołu |
| P16 wydanie | BLOCKED na decyzji release/signing | brak build type release i podpisu |

Ręczne tap/swipe Studio/Backup/MapScreen były BLOCKED przez emulator (physical 320×480 vs override 1080×1440), nie przez kod; automatyczne Espresso i warstwa danych offline przechodzą. Ręczny eksport/restore backupu został udokumentowany śladem `window69.xml`.

## Budowa i uruchomienie

Wymagania: JDK 17 lub 21, Android SDK Platform 35, Gradle 8.9 (CI) lub 8.10.2 (lokalnie). `local.properties` z `sdk.dir=...`.

```
gradle :app:assembleDebug :app:lintDebug :app:testDebugUnitTest --offline
gradle :app:connectedDebugAndroidTest --offline   # emulator/API 34
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`. To build QA (`debuggable=true`), **nie stable** i nie upgrade danych.

Instalacja/uruchomienie przez ADB:

```
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n pl.treasurequest.player/.MainActivity
```

Uprawnienia: lokalizacja „podczas korzystania z aplikacji” (bez tła), kamera/oprogramowanie skanera QR tylko gdy potrzebne. Offline: instalacja pakietu z manifestu/SHA256, weryfikacja kafli i tras; bez pakietu brak linii trasy (jawny fallback). Backup/restore: eksport przez SAF, przywrócenie z potwierdzeniem nadpisania; dane lokalne, bez konta.

## Testy i ograniczenia

- Unit: 128 (w tym Studio parity, backup/restore, offline manifest/dowloader/trasy).
- Instrumented: 6/6 (Adventure 2, Studio 2, Offline 2).
- Firmware/chest: buildy CI; brak testów fizycznych.
- Ograniczenia: brak builda release/signing (S1 OPEN), P8 nieuruchomione, ręczne UI na emulatorze ograniczone rozdzielczością, follow-upy: HUD GPS (`shownArrival`), pozycja 4 Ustawień → dialog CAMERA, `RouteRules` profil `driving` w `routed-foot`, symlink w `OfflinePackage.verifyContents`, restore niewtransakcyjny między magazynami, allowlista tylko envelope (metadata w pack przechodzi round-trip).
- Nie deklarować 1.0 ani stable przed fizycznymi bramkami i decyzją o podpisie.

## Dokumentacja

- [Roadmapa](docs/ACTIVE-ROADMAP.md), [Master Checklist](docs/MASTER-CHECKLIST.md), [P15 plan](docs/P15-PLAN.md), [znane ograniczenia](docs/KNOWN-LIMITATIONS.md), [macierz dowodów](docs/EVIDENCE-MATRIX.md).
- [Backup/restore](docs/P11-BACKUP-RESTORE.md), [offline](docs/P12.2-OFFLINE-IMPLEMENTATION.md), [Studio](docs/P7.A.6-STUDIO.md), [JSON](docs/P7.A-JSON-SCHEMA.md), [firmware](firmware/README.md), [chest](chest/README.md).
- [Zespół/Hermes](docs/HERMES-TEAM.md). Starsze dokumenty etapowe zostają jako historia decyzji.

## Następny krok

P16 (kandydat Android) po decyzji A0 o release buildzie/signingu; potem CI i weryfikacja artefaktu. P8/P10/P13/P14 bez zgody nie wracamy.

## CI maintenance

Trzy workflowy (Android, ESP32, Chest) uruchamiane na `p11p12/integration`; Android/Gradle 8.9, ESP-IDF v5.4.3, chest C3. Brak fizycznej akceptacji i stable signing na tej gałęzi.

