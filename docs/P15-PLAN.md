# P15 — plan QA programowej dla P11/P12 (kandydat Android)

- Data: 2026-12-16
- Baza: `a632f5c96c8c55194622968cf164e18e060fb258` (`p11p12/integration`, worktree `integration-p11-p12`, czysty)
- Role: A7 QA/DevOps (wykonanie), A6 bezpieczeństwo/prywatność (przegląd), A8 dokumentacja (ten plan i rejestry), A0 decyzja/integracja; A4/A5 poprawki błędów L-10/L-22
- Status: **plan do akceptacji A0**; P15 nie jest rozpoczęte jako gate, a P11/P12 pozostają kandydatem

## Cel

Domknąć lub świadomie zaakceptować luki runtime P11/P12 na dokładnym SHA, zbudować dowody
(build/lint/unit/instrumented/emulator, negatywne testy, logi, artefakty) i przygotować
podstawę do decyzji A0: kandydat do P16 czy nie. P15 **nie** jest celem 1.0, stable wydania
ani fizycznej akceptacji.

Punkt wyjścia (zdane): CI Android `49812894376` SUCCESS po retry; 116 unit testów w 13 pakietach
(0 failures/errors/skipped); lint 0 errors / 56 warnings; instrumented 2/2; ESP32 i Chest buildy SUCCESS.
Luki: runtime MBTiles (`OfflineTileProvider`/MapView), UI Studio i backup/SAF, migracja P7,
błąd ustawień pozycja 4, profil `driving` w `RouteRules`, brak stable podpisu/upgrade'u.

## Zakres włączony

1. **Build/statyka na exact SHA**: clean `assembleDebug`, `lintDebug`, `testDebugUnitTest`; powtórzenie po każdej zmianie kodu; zapis XML-i, sum linte, wersji Gradle/JDK/SDK i SHA.
2. **Instrumented/emulator API 34**: istniejące 2/2 + nowe testy UI dla: podglądu Studio, eksportu/importu kopii, potwierdzenia nadpisania, przywrócenia etapu 0/4, odrzucenia złej kopii, braku pakietu/wygaśnięcia i linii prostej, ustawień pozycja 4 (po poprawce).
3. **MBTiles runtime**: wygenerować syntetyczny pakiet MBTiles (znane kafle, manifest, SHA256SUMS) i przetestować `OfflineTileProvider` + `MapView` bez sieci; jeśli właściciel dostarczy realny pakiet, powtórzyć na nim; zmierzyć rozmiar/RAM/czas. Bez realnego pakietu status pozostaje `NOT_RUN`/akceptacja ryzyka.
4. **Negatywne testy**: uszkodzony/podrobiony pakiet, złe sumy, zła wersja/format, przekroczony limit, duplikat ID, anulowanie pobierania, wygasły pakiet, brak trasy → jawnie oznaczona linia prosta, brak linii trasy bez pakietu.
5. **UI/runtime**: dialog podglądu Studio, SAF eksport/import, odwołanie selektora, dialog potwierdzenia, komunikaty „linia prosta / brak trasy”, mapa offline vs online, zgoda na routing (koordynaty do FOSSGIS/OSRM i logi serwera).
6. **Błędy znane**: L-10 `RouteRules` (profil `foot` lub jawna dokumentacja + aktualizacja testu) i L-22 ustawienia pozycja 4 (dialog wersji + test regresyjny/UI). Bez innych zmian kodu bez decyzji A0; testy muszą być aktualizowane razem z kodem.
7. **Bezpieczeństwo/prywatność**: przegląd A6 P11/P12 (SAF/storage, `allowBackup=false`, zakres kopii, brak sekretów, mapy/atrybucja, logi dostawcy, plaintext/debug `run-as`, zależności/SCA jeśli dotyczy). Decyzje A6-01/06/11/14 bez pośpiechu; P15 nie może ich „załatwić”.
8. **Dokumentacja**: aktualizacja `KNOWN-LIMITATIONS.md`, `EVIDENCE-MATRIX.md`, `USER-GUIDE-PL.md`, `RELEASE-NOTES-ANDROID-CANDIDATE.md` po nowym SHA/runie/hashach; `MASTER-CHECKLIST.md`/README tylko przez A0 (A6-12).

## Flaky SystemUI / stabilność emulatora

- Pierwszy run `49810892545` FAIL na emulatorze 2/2 z `Application Not Responding: com.android.systemui` (input dispatch timeout); logcat bez FATAL/AndroidRuntime app. Retry `49812894376` SUCCESS z 116/116 i 2/2. To infrastruktura/emulator, nie dowód błędu aplikacji.
- Protokół P15: ograniczone czasy startu/bootu, jedna jawna próba powtórzenia, zapis logcat/artefaktów w tym samym runie, rozróżnienie `SystemUI`/GMS/infrastruktura od błędu aplikacji. Nie ukrywać FAIL-u i nie wycinać testów. Jeśli ANR wróci, zapisать oba runy i powtórzyć; decyzję o statusie podejmuje A7/A0, nie A8.
- Nie traktować pojedynczego infra-FAIL-u jako regresji app ani nie używać go jako dowodu PASS.

## Dowody wymagane na wyjściu

- CI: SHA, ID runów, kroki/joby, wynik 3 workflowów (Android, ESP32, Chest), upload artefaktów w tym samym runie.
- Testy: liczba pakietów/testów, 0 failures/errors/skipped, nazwy nowych testów negatywnych, wynik instrumented (docelowo >2).
- Lint: 0 errors (warningi zgodnie z baseline i trendem).
- Artefakt: APK/branch, rozmiar, SHA-256, `debuggable`, wersja/versionCode, certyfikat (jeśli release), informacja czy to build lokalny czy CI.
- Logi: logcat bez FATAL/AndroidRuntime app; zapis ANR/systemowych zdarzeń; zrzuty ekranu jeśli dostępne.
- Recenzje: A6 (bezpieczeństwo/prywatność), A7 (QA/CI), A0 (decyzja); A8 doprecyzowuje dokumenty, nie zastępuje recenzji.
- Rejestry: zaktualizowane `KNOWN-LIMITATIONS.md` i `EVIDENCE-MATRIX.md` z nowym SHA/runem/hashem; `USER-GUIDE`/`RELEASE NOTES` bez niezweryfikowanych twierdzeń.

## Kryteria wyjścia (gate)

- Brak otwartych P0/P1; każda luka runtime jest zamknięta albo jawnie zaakceptowana przez A0/A6/A7 z zakresem ryzyka.
- L-10 i L-22: poprawione z testem regresyjnym albo świadomie odrzucone z uzasadnieniem (nie „po cichu”).
- MBTiles: runtime dowiedziiony na syntetycznym/realnym pakiecie albo status `NOT_RUN` z zaakceptowanym ryzykiem (bez twierdzenia, że działa).
- Studio/Backup: UI sprawdzone na emulatorze/urządzeniu albo status `PARTIAL` z konkretnym, akceptowanym zakresem braku dowodu.
- Dokumenty spójne z SHA/runem/hashem; MASTER-CHECKLIST/README tylko po akceptacji A0.
- Brak twierdzeń 1.0, stable podpisu, fizycznego PASS i gotowości P16 bez osobnej akceptacji i zweryfikowanych artefaktów.

## Kolejność i ownerzy

1. A4/A5: poprawki L-10/L-22 + testy (osobne commity, bez mieszania z dokumentacją).
2. A7: build/lint/unit/instrumented/emulator, negatywne testy, logi/artefakty; powtórzenie po poprawkach.
3. A6: przegląd P11/P12 i decyzje ryzyk; A7 weryfikuje dowody.
4. A8: aktualizacja rejestrów/noty/etykiety (draft) na nowe dowody.
5. A0: bramka decyzji (kandydat/P16/odrzucenie) i aktualizacja checklist tylko dla siebie.

Równoległość ograniczona (domyślnie 3); brak fizycznego flasheroveria/aktuatorów i brak stabilnego podpisu.

## Poza zakresem P15

P8 fizyczne/field, P10 tablet, P13/P14 sprzęt, stable release i podpis, 1.0, zmiany gry/nowe funkcje, praca nad aktuatorem, publikacja. Te pozycje pozostają odłożone/zablokowane zgodnie z `ACTIVE-ROADMAP.md` i decyzją właściciela.

## Definicja kandydata vs 1.0

Kandydat: zielony build/tests/CI na SHA, znane ograniczenia udokumentowane, runtime częściowo zweryfikowany, brak stable/1.0. 1.0: wymaga akceptacji właściciela, domknięcia P8/P10/P13/P14 (lub explicit deferral), fizycznej/wydajnościowej weryfikacji i decyzji o podpisie — poza P15.