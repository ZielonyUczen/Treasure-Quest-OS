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
- P9: latest pre-fix run [49754784199](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49754784199) passed build, lint and regressions; both UI tests failed with RootViewWithoutFocusException. All 11 P9 failures showed the same symptom. CI repair adds bounded app-focus preflight, lifecycle synchronization and failure diagnostics; no UI tests removed. Repair verification pending. Stable signing excluded on P9.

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
- [ ] TQ-067 🟡 Zestaw ikon — 10 własnych sprite’ów menu 8×8; pozostałe ekrany i QA otwarte
- [ ] TQ-068 🟡 Ekwipunek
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
- [ ] TQ-097 🟡 Kompletne CI/CD (brak przebiegów P9)
- [ ] TQ-098 ❌ Wydanie 1.0

## Kolejność realizacji

1. Zweryfikować P9 na emulatorze i urządzeniach, dokończyć grafikę, HUD i tablet.
2. Zebrać wyniki wszystkich [17 scenariuszy P8](../tests/p8-field-validation.csv), w tym aktualizacji z zachowaniem danych.
3. Zweryfikować fizyczny Waveshare po identyfikacji rewizji i kopii firmware.
4. Ustalić sprzęt i niezależne zabezpieczenia skrzyni przed fizycznym uruchomieniem.
5. Dopiero po spełnieniu bramek: beta i wydanie 1.0.
