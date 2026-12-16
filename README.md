# Treasure Quest OS — P8 Field Validation

**Status:** P7 Stable Signed Alpha; P8 walidacja na fizycznych urządzeniach (OPEN).

- [Zielony workflow Android — run 49734809108](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/49734809108), commit `b59db61180d054b297e6fb370b4c1747eb183708`: kompilacja, lint, GPS, integracja na emulatorze API 34 i bramka podpisu zakończyły się sukcesem.
- Artefakty tego runu: `Treasure-Quest-OS-stable-signed-alpha` i `Treasure-Quest-QA-reports`. Przed instalacją zweryfikuj APK i zaufany pin podpisu.
- [Plan P8 i kryteria odbioru](docs/P8-FIELD-VALIDATION.md) oraz [rejestr testów fizycznych](tests/p8-field-validation.csv).
- Testy rzeczywistego GPS, kamery, telefonu/tabletu i aktualizacji z zachowaniem danych nie są jeszcze potwierdzone. Nie jest to wydanie 1.0.
- [Bramka integracyjna P7.A.8](docs/P7.A.8-INTEGRATION-TESTING.md) i [misje QR](docs/P7.5-CAMERA-MISSIONS.md).

## Dokumentacja historyczna P4.1

Poniższy opis zachowano jako dokumentację historyczną prototypu. Informacje o braku kompilacji Androida i możliwościach P4.1 nie opisują aktualnego stanu P7/P8; instrukcje budowania i konfiguracji należy zweryfikować z bieżącym kodem i workflow. Do walidacji stosuj plan P8 powyżej.


Rozszerzenie P4 przed firmware ESP32. Zachowano edytor, generator i eksport WGS84 0.3. Projekt Android to **kod źródłowy**, nie APK. Android Studio/SDK i Gradle nie są dostępne w środowisku, więc nie zbudowano ani nie uruchomiono aplikacji na Androidzie. Testowano samodzielny silnik Java i edytor w Chromium z symulowanymi odczytami.

## Uruchomienie edytora
- Otwórz `editor/Treasure-Quest-P4-GPS.html` lub uruchom `python editor/server.py` i wejdź na `http://127.0.0.1:8765` na komputerze. Serwer obsługuje też opcjonalne Ollama (wymaga działającego lokalnego modelu).
- Na telefonie do rzeczywistej geolokalizacji użyj zaufanego HTTPS. Sam plik HTML może nie mieć dostępu do geolokalizacji w zależności od przeglądarki. Mapa OpenStreetMap wymaga internetu.
- Wybierz bezpieczne punkty na ścieżkach po ręcznym sprawdzeniu mapy i terenu. Wygenerowane współrzędne to sugestie, nie wyznaczona trasa piesza. Eksportuj **GPS JSON (WGS84)**, nie podstawowy plik symulatora.

## Budowa aplikacji Android
1. Otwórz główny katalog w Android Studio. Użyj JDK 17, Android SDK Platform 35, Android Gradle Plugin 8.7.3 oraz Gradle 8.9. Gradle wrapper nie został dołączony; w ustawieniach IDE wybierz lokalną instalację Gradle 8.9 lub zainstaluj ją, a następnie wykonaj `gradle wrapper --gradle-version 8.9`.
2. Synchronizuj projekt i użyj Build > Build APK(s) albo `gradle :app:assembleDebug`. Oczekiwany wynik po poprawnej kompilacji: `app/build/outputs/apk/debug/app-debug.apk`.
3. Zainstaluj debug APK na własnym telefonie przez Android Studio/ADB. Minimalny Android 8 (API 26); faktyczną kompatybilność trzeba zweryfikować.
4. Importuj JSON przez systemowy selektor dokumentów, uruchom GPS, przyznaj dokładną lokalizację podczas korzystania z aplikacji. Aplikacja nie prosi o lokalizację w tle. GPS zatrzymuje się przy opuszczeniu ekranu. Zapis postępu pozostaje lokalnie; otwarta, nierozwiązana zagadka wymaga ponownego potwierdzenia GPS po restarcie procesu.
5. Odpowiadaj na zagadki, zbierz trzy klucze i otwórz wirtualną skrzynię. Narracja zależy od dostępności polskiego TTS w systemie. Przycisk Tryb przełącza schemat GPS i radar; to nie mapa ulic ani ścieżek. Fizyczny zamek i multiplayer nie są zaimplementowane. Odpowiedzi i współrzędne są jawne w lokalnym JSON — to prototyp, nie zabezpieczona rywalizacja.
6. Eksport CSV zapisuje czas, numer etapu (0–3), dokładność, odległość od celu, wiek pomiaru, rezultat. Nie zapisuje surowych współrzędnych ani nie wysyła ich do serwera. Dziennik jest w pamięci sesji (limit ok. 1 MB); eksportuj przed zamknięciem aplikacji.

## Filtr GPS (parametry robocze)
- Promień celu ustawiany w edytorze 10–80 m; zalecany start 25–30 m. Android dla finału używa 30 m, ponieważ P4 nie zawiera promienia finału.
- Maksymalna zgłoszona niedokładność: min(15 m, połowa promienia).
- Wiek pozycji ≤5 s; odległość + niedokładność ≤ promień. Dokładność zgłaszana przez system jest estymacją, nie gwarancją.
- Minimum trzy różne odczyty, 5 s w strefie, odstęp między odczytami ≤3,5 s. Zły pomiar zeruje licznik. W przeglądarce interwał jest zależny od systemu; jeżeli telefon raportuje rzadziej, kalibracja może być konieczna.
- Android używa monotonicznego zegara pomiaru GNSS. Edytor korzysta z timestamp przeglądarki. Oba liczą odległość po linii prostej. Azymut jest względem północy, nie orientacji telefonu.

## Testy automatyczne
W katalogu projektu:
```
mkdir -p build-test
javac -d build-test app/src/main/java/pl/treasurequest/player/GpsGate.java tests/GpsGateTest.java
java -cp build-test pl.treasurequest.player.GpsGateTest
node tests/gps-gate.test.cjs
```
Testy Chromium: Python + playwright, Chromium pod `/usr/bin/chromium` (zmień ścieżkę na własnym PC): `python editor/regression.py` i `python editor/gps_browser_test.py`. Testy blokują internet; mapy i Ollama nie są w nich weryfikowane.

## Test terenowy P4.1
Najpierw na otwartym obszarze, potem pod drzewami. Wybierz trzy bezpieczne punkty w parku i finał, rozdziel je o więcej niż sumę promieni, trasa 300–500 m po istniejących ścieżkach. Organizator zatwierdza wszystkie punkty; skrzynia wyłącznie pod nadzorem lub z pozwoleniem zarządcy. Nie umieszczaj jej przy jezdni, wodzie ani w miejscach niedostępnych. Nie uruchamiaj nawigacji na podstawie niezweryfikowanych punktów.
1. Zmierz czas do pierwszego dobrego odczytu przy starcie.
2. Stań poza strefą i sprawdź brak odblokowania; przejdź przez brzeg, zawróć przed 5 s.
3. Wejdź głębiej w strefę i odczekaj do odblokowania; powtórz pod drzewami.
4. Wyłącz GPS, odbierz uprawnienie, włącz tryb samolotowy z GPS (bez sieci), przejdź do innej aplikacji. Sprawdź zachowanie po powrocie.
5. Przejdź pełną przygodę. Eksportuj CSV i wypełnij `tests/field-checklist.csv`.
6. Robocze kryteria: 0 fałszywych odblokowań w 10 prób poza strefą, co najmniej 9/10 poprawnych wejść w 20 s po uzyskaniu dobrego sygnału, ukończenie całej misji offline w Androidzie. To cele do zweryfikowania, nie wyniki pomiarów.

## Stan testów w tej wersji
- Java: PASS 20 asercji.
- JavaScript: PASS 14 asercji.
- Chromium: PASS 24 kombinacje tematów i poziomów, zatwierdzanie, eksport GPS, pełna symulowana gra; oddzielny test symulowanych odczytów GPS i odblokowania pierwszej zagadki.
- Brak kompilacji Androida, pomiarów rzeczywistego GPS, testów map online i testu terenowego.
