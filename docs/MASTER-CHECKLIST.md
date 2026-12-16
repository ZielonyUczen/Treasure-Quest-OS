# Master checklist — Treasure Quest OS

Aktualizacja: 16.12.2026. Gałąź robocza P9; podstawa audytu kodu i dokumentacji: b6b159e83463ed59251c0b5315da76b796613541. Rejestr 98 grupowanych wymagań, nie wyczerpujący wykaz wszystkich kryteriów. ✅ oznacza istniejącą implementację opisaną w repo, nie potwierdzony test fizyczny. 🟡 częściowe; ❌ niewykonane lub brak dowodu. Nie jest to procent gotowości wydania.

| Status | Liczba |
|---|---:|
| Implementacja | 72 |
| Częściowo | 17 |
| Brak / niepotwierdzone | 9 |
| Razem | 98 |

## Dowody CI i stan gałęzi

- [P7 Android run 49734809108](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49734809108): PASS build/lint, GPS, emulator API 34, bramka podpisu; artefakt Stable Signed Alpha i QA, nie wynik testów terenowych. Commit b59db61180d054b297e6fb370b4c1747eb183708.
- [Firmware run 49710480970](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49710480970): PASS V1 i V2, regresja native i ESP-IDF build; wcześniejszy commit 1617ed3f30e70f4d856c28be32d71f5fecf9dfb3. Brak dowodu fizycznego LCD/dotyku/połączenia.
- [Chest run 49704099744](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49704099744): success na main, commit 6c13742804da3e82b51fa51a7b8b8a22628161dd; symulacja, nie fizyczny mechanizm.
- P8: plan i 17 scenariuszy; raport użytkownika o działaniu aplikacji bez indywidualnych wyników; nie oznaczamy wszystkich testów PASS.
- P9: [run 49760499492](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49760499492) PASS (commit 69554ef323a0619ddebd4bdd51b40ae4d089e6ff): build, lint, regresje, emulator API 34 i polityka podpisu. Naprawiono konflikt instalacji APK po preflight; podpis stabilny celowo pominięty. Nie jest to wynik dla późniejszych commitów.
- Decyzja właściciela: P8, P10, P13, P14 odłożone. Statusy wymagań nie są automatycznie zaliczane ani usuwane. [Aktywna roadmapa](ACTIVE-ROADMAP.md).

- CI maintenance: run [49767905433](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49767905433) PASS including the shared inventory sprites. Node24 migration run [49773240970](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49773240970) passed build/lint/regressions but emulator exited before boot after the command-line tools default changed. Pin 12266719 (previous successful toolchain); rerun all three P9 workflows. New result pending; hardware builds are compilation/simulation only.

## Silnik gry — 10/10

[Dokumentacja źródłowa](../P4.9-LAUNCHER.md)

- [x] TQ-001 Menu główne
- [x] TQ-002 Nowa gra
- [x] TQ-003 Kontynuacja gry
- [x] TQ-004 Demo
- [x] TQ-005 Misje terenowe
- [x] TQ-006 Zagadki
- [x] TQ-007 Podpowiedzi
- [x] TQ-008 Zdobywanie kluczy
- [x] TQ-009 Finał wirtualny
- [x] TQ-010 Osiągnięcia

## Adventure Studio — 7/8

[Dokumentacja źródłowa](../docs/P7.A.6-STUDIO.md)

- [x] TQ-011 Kreator
- [x] TQ-012 Fabuła
- [x] TQ-013 Etykieta trudności
- [x] TQ-014 Edycja misji
- [x] TQ-015 Współrzędne
- [x] TQ-016 Import JSON
- [x] TQ-017 Eksport JSON
- [ ] TQ-018 🟡 Rozbudowany podgląd przygody

## GPS i kalibracja — 8/8

[Dokumentacja źródłowa](../P4.5-CALIBRATION.md)

- [x] TQ-019 Kalibracja
- [x] TQ-020 Kontrola dokładności
- [x] TQ-021 Filtrowanie
- [x] TQ-022 Stabilizacja
- [x] TQ-023 Strefy
- [x] TQ-024 Wejście do strefy
- [x] TQ-025 Diagnostyka
- [x] TQ-026 Pomiary organizatora

## Mapy i nawigacja — 7/8

[Dokumentacja źródłowa](../P4.3-MAPS.md)

- [x] TQ-027 OpenStreetMap
- [x] TQ-028 Radar
- [x] TQ-029 Kompas
- [x] TQ-030 Pozycja gracza
- [x] TQ-031 Cel
- [x] TQ-032 Trasa piesza online
- [x] TQ-033 Dystans i ETA
- [ ] TQ-034 🟡 Pełne mapy i routing offline

## Misje kamerowe — 7/7

[Dokumentacja źródłowa](../docs/P7.5-CAMERA-MISSIONS.md)

- [x] TQ-035 Skanowanie QR
- [x] TQ-036 Wskazówki QR
- [x] TQ-037 Przedmioty QR
- [x] TQ-038 Walidacja kodu
- [x] TQ-039 Anulowanie
- [x] TQ-040 Wygasanie sesji skanu
- [x] TQ-041 Ochrona przed powtórzeniem skanu w silniku

## Biblioteka i zapisy — 5/6

[Dokumentacja źródłowa](../P7.3-LIBRARY-AND-COMPASS.md)

- [x] TQ-042 Biblioteka
- [x] TQ-043 Zapis postępu
- [x] TQ-044 Przywracanie
- [x] TQ-045 Nadpisywanie
- [x] TQ-046 Usuwanie
- [ ] TQ-047 🟡 Kompletna kopia i odtworzenie danych

## Multiplayer — 8/8

[Dokumentacja źródłowa](../P4.6-MULTIPLAYER.md)

- [x] TQ-048 Host
- [x] TQ-049 Uczestnicy (do 8 urządzeń)
- [x] TQ-050 Wi-Fi
- [x] TQ-051 Hotspot
- [x] TQ-052 Parowanie QR
- [x] TQ-053 Synchronizacja
- [x] TQ-054 Szyfrowanie AES-GCM
- [x] TQ-055 Ponowne połączenie

## Audio i animacje — 8/8

[Dokumentacja źródłowa](../P4.7-AUDIO.md)

- [x] TQ-056 Polski TTS (zależny od systemu)
- [x] TQ-057 Efekty
- [x] TQ-058 Animacja kluczy
- [x] TQ-059 Animacja wirtualnej skrzyni
- [x] TQ-060 Cząsteczki
- [x] TQ-061 Ustawienia narratora
- [x] TQ-062 Ustawienia efektów
- [x] TQ-063 Wyłączanie animacji

## Pixel Adventure — 1/9

[Dokumentacja źródłowa](../docs/P9-PIXEL-ADVENTURE.md)

- [ ] TQ-064 🟡 Kompletny styl pixel art
- [ ] TQ-065 🟡 Tekstury drewna, kamienia i trawy — wzory 8×8 i renderer paneli zaimplementowane; QA i rozszerzenie na pozostałe ekrany otwarte
- [ ] TQ-066 🟡 Pikselowe krajobrazy (pierwszy renderer 80×40)
- [ ] TQ-067 🟡 Zestaw ikon — atlas rozszerzony do 13 sprite’ów 8×8, wspólny renderer menu i ekwipunku; nowe CI i pozostałe ekrany otwarte
- [ ] TQ-068 🟡 Ekwipunek — sprite'y klucza, zamknięcia i skrzyni, stan bez pakietu; nowe QA otwarte
- [ ] TQ-069 🟡 Typografia 8-bitowa (obecnie monospace)
- [x] TQ-070 Sześć palet
- [ ] TQ-071 🟡 Pełny Game HUD
- [ ] TQ-072 🟡 Dedykowana Tablet Edition — adaptacyjne menu dwupanelowe od 720 dp szerokości i 360 dp wysokości; HUD, pozostałe ekrany i test tabletu otwarte

## ESP32-S3 — 8/9

[Dokumentacja źródłowa](../firmware/P5.3-P6-INTEGRATION.md)

- [x] TQ-073 Firmware
- [x] TQ-074 LCD
- [x] TQ-075 Dotyk
- [x] TQ-076 LVGL
- [x] TQ-077 Wi-Fi
- [x] TQ-078 Łącze Android (tylko odczyt)
- [x] TQ-079 Kompas i dane nawigacyjne
- [x] TQ-080 Diagnostyka
- [ ] TQ-081 🟡 Optymalizacja pamięci i wydajności

## Fizyczna skrzynia — 0/9

[Dokumentacja źródłowa](../chest/README.md)

- [ ] TQ-082 🟡 Sterownik — symulacja
- [ ] TQ-083 ❌ Zasilanie
- [ ] TQ-084 ❌ Mechanizm otwierania
- [ ] TQ-085 ❌ Fizyczne czujniki
- [ ] TQ-086 🟡 Autoryzacja — model symulacyjny
- [ ] TQ-087 ❌ Komunikacja z fizycznym sterownikiem
- [ ] TQ-088 🟡 Zabezpieczenia — model symulacyjny
- [ ] TQ-089 ❌ Niezależne otwieranie mechaniczne
- [ ] TQ-090 ❌ Testy mechaniczne

## QA i wydanie — 3/8

[Dokumentacja źródłowa](../docs/P8-FIELD-VALIDATION.md)

- [x] TQ-091 Regresja automatyczna
- [x] TQ-092 Emulator Android — P7
- [ ] TQ-093 🟡 Testy telefonu (użytkownik zgłosił działanie aplikacji, brak szczegółowych wyników)
- [ ] TQ-094 ❌ Potwierdzone testy tabletu
- [ ] TQ-095 ❌ Udokumentowane testy terenowe
- [x] TQ-096 Podpisana Alpha P7 (artefakt dostępny; migracja urządzenia niezweryfikowana)
- [ ] TQ-097 🟡 CI P9 PASS dla bazowego commita; nowy artefakt debug QA do weryfikacji; wydanie stabilne otwarte
- [ ] TQ-098 ❌ Wydanie 1.0

## Kolejność realizacji

P9 → P11 → P12 → P15 (QA programowe) → kandydat wydania Android. P8/P10/P13/P14 odłożone na później; pełne 1.0 pozostaje otwarte. Szczegóły: [ACTIVE-ROADMAP](ACTIVE-ROADMAP.md).

CI follow-up: [49776895956](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49776895956) failed at AdventureIntegrationTest.fullFieldJourneyAllSixWorlds (ZXing NotFoundException), before emulator startup. Integration test now uses fixed valid QR fixtures and a 420px bitmap matching production plus TRY_HARDER detection; real QR encode/decode and all engine assertions remain. This is a proposed reproducibility repair, not a confirmed camera fix. All three workflows requested for the new SHA; result pending.
