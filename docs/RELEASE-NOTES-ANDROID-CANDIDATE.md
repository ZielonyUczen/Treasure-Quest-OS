# Notatki wydania — kandydat Android P11/P12 (DRAFT, nieopublikowane)

- Data: 2026-12-16
- Gałąź/SHA: `p15/agent-a08` na bazie `a632f5c96c8c55194622968cf164e18e060fb258` (`p11p12/integration`)
- Status: **draft do przeglądu A0/A6/A7; nieopublikowane**. To nie jest stable release, 1.0 ani fizyczna akceptacja. Nie dystrybuować bez akceptacji A0 i zweryfikowanych artefaktów.

## 1. Build i identyfikacja

- `applicationId`: `pl.treasurequest.player`
- `versionName`: `1.6.1-p7-qa-alpha`
- `versionCode`: `16`
- `minSdk`: 26 (Android 8.0), `targetSdk`: 34, `compileSdk`: 35
- Typ buildu: **debug**, `debuggable=true`, bez R8, bez builda `release`/`signingConfigs`
- Certyfikat: debug (nie stał/stable); debug keystore może różnić się między maszami/buildami
- SHA bazowy: `a632f5c96c8c55194622968cf164e18e060fb258`

## 2. Artefakty i dowody CI

- Android CI run `49812894376` — SUCCESS (po retry). Run `49810892545` — FAIL na kroku emulatora 2/2 z `Application Not Responding: com.android.systemui` (input dispatch timeout), bez FATAL/AndroidRuntime app; to infrastruktura/emulator, nie błąd aplikacji. Retry nie wysłał APK QA (pierwszy run miał APK, ale padł przed uploadem); build/lint zielone.
- ESP32 CI `49810853616` — SUCCESS (v1/v2). Chest CI `49810859263` — SUCCESS (C3 symulacja).
- Testy: 116 unit testów w 13 pakietach, 0 failures/errors/skipped; instrumented 2/2 (`nativeDemoFullJourney`, `restoreFieldProgressAcrossRecreation`); lint 0 errors / 56 warnings.
- Lokalny debug APK w worktree `integration-p11-p12` (build 2026-12-16 13:42 z czystego a632f5c): `app-debug.apk`, 1 098 168 B, SHA-256 `a0bb83f12efccad670b3bf08a46e563b0d49ffe329c782cb6a508ffd985c2816`.
  **To jest build lokalny, nie artefakt CI i nie do dystrybucji.** Przed jakimkolwiek wydaniem ponownie zbudować/zaciągnąć artefakt z CI i zastosować jego hash.

## 3. Co jest nowe

- P9 (baza): Pixelify Sans 400/700 z polskimi diakrytykami i OFL w `assets`, typografia/launcher, HUD z `GameHudState`, ekwipunek z `InventoryState`, 13 sprite'ów, guard pustego ekwipunku, menu ≥720×360 dp (adaptacyjnie), powtarzalne fixture'y QR (marker 420 px) i poprawka `res/font/OFL.txt`.
- P11: read-only podgląd i walidacja draftu Adventure Studio (`StudioPreview`: misje, trasa, błędy/ujawnienia; bez zapisu/grania w podglądzie) oraz wersjonowana kopia/odtworzenie danych (`BackupCodec`/`BackupStore`): pakiet + etap + osiągnięcia, limity 4 MB/1 MB, walidacja allowlista, atomowy zapis z weryfikacją i rollbackiem, potwierdzenie nadpisania, odrzucenie złych/przyszłych kopii.
- P12: pakiet offline `tq-offline-<area>-<vintage>` z `manifest.json`, `data/tiles.mbtiles`, `routes/*.json`, `SHA256SUMS` i licencjami; walidacja manifestu (bbox, zoom, profil `foot`, ważność 1–180 dni, ścieżki, rozmiar ≤150 MB), instalacja HTTPS z sumami/anulowaniem/atomiczny move, quota 2 pakiety/250 MB/8 MB wolne; trasy wstępnie policzone dopasowane po etapie i końcach (±150 m), bez pakietu/wygaśnięcia — jawnie oznaczona linia prosta, nie trasa; `OfflineTileProvider`/osmdroid dla MBTiles (skompilowane, runtime niezweryfikowany).
- Poprawki/utrzymanie: usunięcie nieprawidłowego `res/font/OFL.txt` (licencja w `assets`), fixture'y QR powtarzalne, lint/build po integracji.

## 4. Znane ograniczenia (skrót; pełna lista w `KNOWN-LIMITATIONS.md`)

- Runtime MBTiles/MapView niezweryfikowany; fixture'y placeholderowe, brak realnego pakietu (L-07/L-08).
- UI Studio i backup/SAF/import/eksport/potwierdzenie nieprzetestowane runtime; tylko JVM/kompilacja (L-13).
- Migracja P7→candidate i upgrade niezweryfikowane (L-15).
- Brak build/release i stable podpisu; APK debug/debuggable, brak upgrade'u P7, konflikt certyfikatów może wymagać odinstalowania (L-16).
- Ustawienia pozycja 4 „Informacje o wersji” otwiera dialog P7.5 CAMERA (L-22).
- `RouteRules` używa profilu `driving` na `routed-foot` mimo obietnicy trasy pieszej; test utrwala bieżący URL; żywy test na danych zastępczych dał 200 i tę samą trasę, ale to nie dowód dla wszystkich terenów (L-10).
- P8/fizyczne (17/17 NOT_RUN), P10/P13/P14 odłożone, brak pomiarów urządzenia, brak dostępności (TalkBack/duży tekst/obrót/tablet), brak fizycznego QR/kamery (L-04…L-19).
- Dane lokalne niezaszyfrowane przez apkę (debug `run-as`), kopia bez szyfrowania, brak wersji 2/migracji, zakres kopii bez ustawień/zgód/danych map/kluczy drużyny/ESP32/logu GPS (L-14/L-19).

## 5. Instalacja i weryfikacja

1. Skopiuj APK do urządzenia (nie z Play), zainstaluj zgodnie z polityką źródeł.
2. Przed instalacją nad starszą wersją: zrób kopię zapasową danych, jeśli istnieje; świadomie zdecyduj o upgrade/nadpisaniu. Nie zakładaj migracji P7.
3. Po uruchomieniu sprawdź wersję `1.6.1-p7-qa-alpha` (uwaga: pozycja 4 Ustawień ma błąd L-22) i `versionCode` 16; porównaj SHA-256/plik z komunikacji dystrybucji.
4. Sprawdź certyfikat (`apksigner`/`keytool`), jeśli dystrybucja wymaga; debug cert nie jest stały/stable.
5. Przed odinstalowaniem: eksport kopii, jeśli chcesz zachować dane; `allowBackup=false` nie zastępuje kopii użytkownika.
6. Testy krytyczne: start, GPS/radar, jedna misja, import/eksport kopii (jeśli dostępne), Studio preview (jeśli dostępne), offline z pakietem (jeśli dostarczony). Brak fizycznego PASS.

## 6. Polityka dystrybucji i podpisu

- Niniejszy dokument jest draftem; publikacja/rozdawanie wymaga akceptacji A0, przeglądu A6 i potwierdzenia A7 (artefakt/hash/CI).
- Brak stable wydania, brak 1.0, brak fizycznej akceptacji, brak obietnicy upgrade'u P7→candidate.
- Nie używać kluczy podpisujących/stable na tym gałęzi; nie publikować artefaktów debug jako „stable”.
- Etykieta kandydata (D5) wymaga osobnego dokumentu i zweryfikowanych artefaktów; ta nota nie jest etykietą wydania.

## 7. Następne kroki (owner)

- A4/A5: poprawki L-10 (`RouteRules` profil) i L-22 (ustawienia pozycja 4) + testy regresyjne.
- A7: P15 build/lint/unit/instrumented/emulator, MBTiles runtime, negatywne testy, logi/artefakty, powtórzenie po poprawkach.
- A6: przegląd P11/P12 (storage/SAF, mapy/prywatność, zależności) i decyzje ryzyk.
- A8: zaktualizować tę notę, `USER-GUIDE-PL.md`, `KNOWN-LIMITATIONS.md`, `EVIDENCE-MATRIX.md` po nowych dowodach; przygotować D5 etykiety dopiero z artefaktami.
- A0: decyzja bramki (kandydat/P16/odrzucenie) i aktualizacja checklist tylko dla siebie.

## 8. Oświadczenie

Ten dokument opisuje stan kodu/dowodów na `a632f5c` w dniu 2026-12-16. Nie zawiera niezweryfikowanych twierdzeń o 1.0, stable podpisie, fizycznym działaniu ani gotowości P16. Część funkcji jest skompilowana/niezuruchomiona runtime; statusy szczegółowe są w `EVIDENCE-MATRIX.md` i `KNOWN-LIMITATIONS.md`.