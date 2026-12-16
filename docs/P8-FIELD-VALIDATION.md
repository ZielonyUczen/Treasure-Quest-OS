# P8 — walidacja terenowa i stabilizacja Androida

Status: OPEN — testy fizyczne jeszcze nie wykonane. Baza: P7, commit b59db61180d054b297e6fb370b4c1747eb183708, [CI 49734809108](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49734809108). CI potwierdza build, lint, regresje GPS, emulator API 34 i bramkę podpisu. Dostępne artefakty Stable Signed Alpha oraz QA; nie stanowią dowodu testów fizycznych.

## P8.1 — instalacja i identyfikacja
1. Pobierz Stable Signed Alpha z powyższego runu, rozpakuj ZIP. Sprawdź sumę APK z SHA256SUMS (Windows: Get-FileHash -Algorithm SHA256) oraz certyfikat przez Android SDK apksigner verify --print-certs; porównaj z zaufanym pinem właściciela projektu, nie tylko z plikiem w ZIP.
2. Zapisz model telefonu/tabletu, Android, wersję APK, commit, SHA256 i datę. Zrób kopię danych przygód i postępu przed instalacją. Nie odinstalowuj wcześniejszej wersji bez kopii; przy konflikcie podpisów zatrzymaj test.
3. Zainstaluj na telefonie i tablecie (ADB lub lokalny instalator), uruchom demo, zanotuj wynik.

## P8.2 — testy terenowe
Użyj zweryfikowanej pieszo, legalnej i bezpiecznej trasy: trzy punkty i finał, bez ruchu drogowego i wody. Testuj na postoju, nie uruchamiaj fizycznej skrzyni. Zachowaj istniejące kryteria i scenariusze tests/field-checklist.csv.

## P8.3 — testy funkcjonalne i odporności
- Pełne demo, pełna misja WGS84 offline (z wcześniej zaimportowaną przygodą), błędna odpowiedź, podpowiedź, trzy klucze i wirtualna skrzynia.
- Odmowa i cofnięcie uprawnień GPS/kamery, brak precyzyjnej lokalizacji, utrata sygnału, powrót z tła, wyłączenie procesu, restart telefonu.
- Fizyczne znaczniki QR: poprawny, błędny, powtórzony i anulowany skan; ponowne potwierdzenie GPS zgodnie z zasadami silnika.
- Telefon i tablet: obrót, skalowanie tekstu, mały ekran, klawiatura, kontrast i wszystkie sześć motywów, polski TTS, zachowanie offline oraz zgoda na mapy. Sprawdź LAN/Waveshare, jeśli sprzęt jest dostępny; nie zastępuj testu symulacją.
- Kopia/odtworzenie danych i aktualizacja pomiędzy dwoma podpisanymi buildami z tego samego zaufanego klucza. Zweryfikuj pin, użyj adb install -r, sprawdź zapis postępu i bibliotekę. Nie ujawniaj klucza ani hasła; nie uruchamiaj podpisywania na niezaufanym kodzie.
- Eksport CSV sesji przed zamknięciem, bez surowych współrzędnych i danych osobowych w publicznych raportach.

## P8.4 — bramka jakości
Wymagane 0/10 fałszywych odblokowań poza strefą; >=9/10 stabilnych wejść w 20 s po dobrym GPS; brak blokujących awarii i utraty danych; ukończenie misji offline; test aktualizacji i wymagane scenariusze P7.A.8 potwierdzone na fizycznym sprzęcie. Zapisz PASS/FAIL/BLOCKED/NOT_RUN dla każdego testu w tests/p8-field-validation.csv. Każdy FAIL: odtwarzalne kroki, spodziewany/rzeczywisty wynik, zanonimizowany log lub screenshot; poprawka i retest. Nie publikuj 1.0 ani nie scalaj P8 jako zatwierdzonego przed spełnieniem bramki. Brak sprzętu oznacza BLOCKED, nie PASS.

## Następny krok
Właściciel projektu instaluje pakiet na urządzeniach i wykonuje P8.1. Zespół naprawia udokumentowane błędy, ponawia CI, a następnie prowadzi retest. P8 nie zmienia firmware ani nie uruchamia fizycznego zamka.
