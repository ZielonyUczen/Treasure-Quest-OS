# Treasure Quest OS — instrukcja użytkownika (Android, kandydat P11/P12)

- Wersja dokumentu: 2026-12-16 (draft)
- Aplikacja: `1.6.1-p7-qa-alpha`, versionCode 16, minSdk 26 (Android 8.0+), targetSdk 34, compileSdk 35
- SHA/gałąź opisu: `a632f5c96c8c55194622968cf164e18e060fb258` (`p11p12/integration`)
- Status: **kandydat testowy, nie stable, nie 1.0, nie do produkcji**. Dokument opisuje kod i udokumentowane zachowanie; część funkcji P11/P12 nie miała testu runtime (patrz „Ograniczenia” i `KNOWN-LIMITATIONS.md`). Instrukcja nie jest dowodem, że funkcja działa na urządzeniu.

## 1. Czym jest ten kandydat

Treasure Quest OS to gra terenowa z misjami terenowymi, zagadkami, misjami kamerowymi (QR), mapą/radarem, biblioteką przygód, kopią zapasową danych i Adventure Studio (kreator/podgląd przygód). Na Androida działa tryb solo; drużyny i ESP32/skrzynia są ograniczone/symulowane.

Ten build zawiera prace P9 (typografia, HUD, ekwipunek, sprite'y), P11 (podgląd Studio, wersjonowana kopia/odtworzenie danych) i P12 (pakiet offline MBTiles, trasy wstępnie policzone, fallback linii prostej). To nie jest wydanie stabilne ani 1.0.

## 2. Wymagania i instalacja

- Android 8.0 (API 26) lub nowszy; GPS włączony do gry terenowej; internet wymieniony tylko do mapy online/trasy online (offline działa bez sieci, jeśli jest pakiet).
- APK debug candidate, nie z sklepu Play. Zainstaluj na urządzeniu, które możesz odinstalować; przed instalacją nad starszą wersją zrób kopię zapasową danych (jeśli już jej masz) i pamiętaj, że debug build może mieć inny certyfikat niż starszy build.
- **Nie instaluj jako aktualizację stable P7 bez świadomej decyzji**: brak wspieranego upgrade'u/migracji P7→candidate nie został zweryfikowany. Konflikt certyfikatów może wymagać odinstalowania (z utratą danych, jeśli nie masz kopii). Najpierw kopia zapasowa, potem decyzja.
- Weryfikacja artefaktu: porównaj nazwę pliku, wersję (`1.6.1-p7-qa-alpha`, versionCode 16) i SHA-256 podany w notach/kanale dystrybucji. Build lokalny ma inny hash niż artefakt CI, jeśli toolchain/klucz debug różnią się.
- Odinstalowanie: dane aplikacji mogą zniknąć; użyj funkcji kopii zapasowej, jeśli chcesz je zachować. `android:allowBackup="false"` wyłącza automatyczny backup Androida.

## 3. Pierwszy uruchomienie i menu główne

Po starcie zobaczysz launcher z sekcjami:

- **Graj i odkrywaj**: Przygoda testowa (bez GPS), Własny JSON, Nowa gra/Kontynuuj, Mapy i radar/Multiplayer.
- **Twój świat**: Biblioteka przygód, Adventure Studio/Osiągnięcia.
- **Dostosuj system**: Motywy/Ustawienia, ESP32-S3 (symulacja/terminal).

„Nowa gra” pozwala wybrać demo bez GPS, własny JSON, import JSON lub restart zapisanej gry. „Kontynuuj” wznawia zapisany etap, jeśli jest dozwolony. Biblioteka zawiera zapisy/postępy; Adventure Studio służy do projektowania/przeglądania przygód (polecenia w sekcji 8).

## 4. Gra terenowa

1. Wczytaj przygodę GPS (Nowa gra → import/własny JSON lub Kontynuuj). Włącz GPS i pozwól aplikacji zdobyć pomiar.
2. Przy podejściu do celu aplikacja wykrywa przybycie (warunki świeżości/dokładności GPS w kodzie). Zadanie może być zagadką tekstową, QR/kamerową lub mieć przedmiot.
3. Rozwiąż zagadkę (wpisz odpowiedź, użyj podpowiedzi, sprawdź) lub zeskanuj QR i potwierdź pozycję GPS. Po odpowiedzi/zdaniu zadania aplikacja zapisuje postęp i przechodzi do kolejnej misji.
4. Po trzech misjach pojawia się finał/skarb. Osiągnięcia (liczba kluczy, ukończone przygody) są lokalne.
5. Plecak pokazuje przedmioty/licznik; „Narzędzia organizatora” dają dostęp do demo, eksportu gry, diagnostyki GPS, drużyny, audio/motywu i statusu motywu.

Uwagi: misje kamerowe wymagają trybu solo; skan QR korzysta z zewnętrznej apki ZXing, a nie z własnej kamery/CameraX. Fizyczne skanowanie nie było testowane na urządzeniu (patrz ograniczenia). Nie umieszczaj znaczników QR na cudzej własności bez zgody; przy misjach terenowych zachowaj bezpieczeństwo i towarzysz dzieciom.

## 5. Mapy, radar i trasa

- **Radar** działa lokalnie na podstawie GPS i celu; pokazuje dystans/kierunek, gdy pomiar jest ważny.
- **Mapa świata** to opcjonalna mapa online (OSM/osmdroid). Otwarcie mapy może wymagać zgody, bo kafelki ujawniają dostawcy przybliżony obszar. Trasa piesza wymaga **osobnej** zgody na przesłanie aktualnej pozycji i współrzędnych celu do publicznego serwera FOSSGIS/OSRM; serwer może logować zapytania. Trasa jest orientacyjna, nie gwarancją dostępu.
- **Offline (P12)**: jeśli zainstalujesz pakiet obsługujący obszar i etap, aplikacja użyje trasy wstępnie policzonej z pakietu. Bez pakietu, po wygaśnięciu lub przy niezgodnych końcach nie pokazuje fałszywej trasy — pokazuje **jawnie oznaczoną linię prostą** (radar/dystans), a nie trasę. Linia prosta nie jest trasą nawigacyjną.
- Trasy w pakiecie są wstępnie policzone; brak turn-by-turn, auto-reroutingu, ruchu i przeliczania na żywo. Trasa online używa profilu zgodnego z obietnicą „piesza” — obecnie w kodzie występuje niespójność profilu (patrz ograniczenia); po poprawce aplikacja powinna używać profilu pieszego.
- Bez pakietu offline mapa online może działać po zgodzie; bez internetu i bez pakietu radar/dystans lokalnie działają, ale mapa/trasa nie.

## 6. QR i misje kameralne

- Zadanie kamerowe pojawia się po przybyciu; otwórz kamerę/zeskanuj QR (zewnętrzna apka ZXing), a następnie potwierdź pozycję GPS. Skan jest jednorazowy i dotyczy aktywnej misji; po kamerze GPS wznawia się poza menu.
- W Ustawieniach → „Zadania kamerowe QR” można edytować aktywną prawdziwą grę GPS: pokazać istniejący QR, ustawić podpowiedź/przedmiot QR lub wrócić do zwykłej zagadki. Zmiana zapisuje pakiet i **resetuje postęp gry** (z potwierdzeniem). Nie zmieniaj tego w trakcie ważnej sesji bez kopii.
- Znaczniki QR są danymi scenariusza, nie poświadczeniami konta. Aplikacja nie robi zdjęć ani nie wysyła ich; nie ma AR/rozszerzenia obiektów.
- Uprawnienie CAMERA jest zadeklarowane w manifeście, ale aplikacja używa zewnętrznej apki ZXing i nie prosi o nie samo (znane ryzyko/decyzja A6-10); skanowanie zależy od zainstalowanej apki ZXing i kamery.

## 7. Biblioteka, zapisy i kopia zapasowa

- **Biblioteka**: zapisy/postępy przygód; można wczytać, nadpisać (z potwierdzeniem) lub usunąć. To osobny mechanizm od kopii zapasowej.
- **Kopia zapasowa (P11)**: Ustawienia → „Kopia zapasowa danych” tworzy kopię w pamięci aplikacji i proponuje zapis pliku przez systemowy selektor (SAF). „Przywróć kopię zapasową” wczytuje plik, waliduje, pokazuje skrót (data, przygoda, etap, osiągnięcia) i po potwierdzeniu zastępuje stan aktywny; poprzednia kopia jest zapisywana jako `backup-previous.json`.
- Format: JSON, `formatVersion` 1, maks. 4 000 000 bajtów, pakiet ≤ 1 000 000 bajtów. Zawiera pakiet przygody, etap (0–4) i osiągnięcia (klucze/ukończone). Nie zawiera ustawień, zgód, danych map, kluczy drużyny, klucza ESP32 ani logu GPS. Tokeny QR misji są częścią pakietu (dane scenariusza, nie poświadczenia).
- Ograniczenia: brak szyfrowania kopii przez aplikację, brak fsync katalogu (krótkie okno po zapisie), brak wersji 2/migracji wielo-przyborniowych, przywrócenie w trakcie sesji drużyny jest zablokowane do opuszczenia sesji. Dane lokalne nie są szyfrowane przez apkę; `allowBackup=false` wyłącza automatyczny backup Androida.
- Błąd znany: pozycja 4 menu Ustawienia („Informacje o wersji”) otwiera dialog informacyjny P7.5 CAMERA zamiast informacji o wersji. Nie ma obecnie alternatywnej ścieżki wersji; zgłoś/popraw wg statusu L-22. To nie utrata danych.

## 8. Adventure Studio

Studio służy do projektowania/przeglądania przygód (demo lub terenowa). W oknie Studio można:

- otworzyć demo lub szkic, wstawić/edytować dane misji (pytanie, odpowiedź, podpowiedź, typ zadania, współrzędne),
- użyć „Podglądu przygody”: aplikacja pokazuje model przygody (misje, trasę, błędy/ujawnienia) bez zapisywania/grania; podgląd nie modyfikuje szkicu,
- sprawdzić poprawność/draft i zapisać szkic w pamięci aplikacji, wyeksportować JSON przez selektor lub rozgryć draft terenowy (po potwierdzeniu),
- wczytać istniejący pakiet JSON.

Studio jest trybem read-only w podglądzie; nie zapisuje tymczasowo ani nie gra bez jasnej akcji. Funkcja jest nowa i jej pełny przegląd UI jest w P15 (dialog nie był uruchamiany w emulatorze w ramach P11/P12). Nie oczekuj, że podgląd zastąpi testy terenowe.

## 9. Ustawienia i dostosowanie

Menu Ustawienia zawiera (w tej kolejności):

1. Audio i animacje
2. Motyw graficzny (automatyczny lub jeden z sześciu motywów)
3. Diagnostyka GPS (jakość/filtr; filtrowanie pozycji nie zmienia progów zagadek)
4. Eksport CSV (log diagnostyczny bez surowych współrzędnych)
5. Informacje o wersji — **obecnie otwiera dialog P7.5 CAMERA (błąd L-22)**
6. Zaawansowane: kalibracja terenowa
7. Eksport przygody GPS
8. Zadania kamerowe QR
9. Kopia zapasowa danych
10. Przywróć kopię zapasową

Dostępność: aplikacja ma motywy/kontrast, ale brak potwierdzonego testu TalkBack, dużego tekstu i obrotu (P9.2/P10 niepotwierdzone). Nie zakładaj, że funkcje dostępności są zweryfikowane.

## 10. Multiplayer i ESP32/skrzynia

- **Drużyna/QR**: tworzenie/dołączanie drużyny, parowanie QR, do 8 urządzeń, synchronizacja i szyfrowanie AES-GCM dla kanału. To nadal ograniczone; autoryzacja postępu przy dołączaniu/przyspieszaniu etapu jest otwartym ryzykiem (A6-01), a cykl życia klucza/parowania ma otwarte punkty (A6-06). Nie używaj do ważnych akcji bez akceptacji ryzyka. Sekrety (klucze sesji, kody zaproszeń) nie są eksportowane w kopii zapasowej.
- **ESP32-S3/skrzynia**: aplikacja może pokazać terminal/połączenie z lokalnym adresem i kodem na Waveshare; to model symulacji/read-only, nie fizyczny sterownik. P14 (fizyczna skrzynia) jest odłożone; nie próbuj otwierać skrzyni bez fizycznego protokołu i zgody.

## 11. Rozwiązywanie problemów

- **Aplikacja nie startu / crash**: sprawdź, czy APK to ten kandydat, czy system ma miejsce, czy nie ma konfliktu certyfikatów; jeśli po aktualizacji nie startuje, rozważ odinstalowanie po eksporcie kopii (debug cert może się różnić). Nie zakładaj, że dane przetrwają automatycznie.
- **Brak GPS / „Oczekiwanie na dokładny GPS”**: włącz lokalizację/GPS w Androidzie, sprawdź niebo i czy aplikacja ma uprawnienia lokalizacji; pomiar musi być świeży i w granicach progów. W pomieszczeniu GPS może nie działać.
- **Mapa pusta / brak trasy**: sprawdź zgodę na mapę online i internet; offline wymaga zainstalowanego pakietu dla obszaru/etapu. Bez pakietu pokaże się linia prosta lub brak trasy — to nie awaria, jeśli komunikat to wskazuje. Pakiet po wygaśnięciu wymaga odświeżenia/odnowienia.
- **Kopia nie otwiera się / odrzucona**: sprawdź format JSON, wersję (1), rozmiar (≤ 4 MB), zgodność pakietu i czy to nie demo; aplikacja powinna odrzucić zamiast cicho modyfikować dane. Przywróć po potwierdzeniu; w sesji drużyny najpierw opuść drużynę.
- **Studio nie pozwala zapisać/rozgryć**: sprawdź błędy/ujawnienia w podglądzie (brak misji, zły układ współrzędnych, zła wersja, dane demo itd.). Draft jest w pamięci aplikacji; eksport przez selektor.
- **QR nie skanuje**: użyj działającej apki ZXing, dobrego oświetlenia/kontrastu, upewnij się, że kod jest aktualny dla misji i trybu solo. Fizyczny skan nie był testowany.
- **Ustawienia → Informacje o wersji** otwiera CAMERA: znany błąd L-22; nie ma jeszcze innej ścieżki wersji.

## 12. Prywatność i dane

- Lokalizacja/GPS: potrzebna do gry terenowej; aplikacja używa współrzędnych do zagadek, radaru i (za zgodą) trasy online. Log CSV diagnostyczny nie zawiera surowych współrzędnych (etap, dokładność, dystans, wiek, wynik, filtr).
- Mapa/trasa online: kafelki OSM ujawniają dostawcy przybliżony obszar; trasa wysyła aktualną pozycję i cel do FOSSGIS/OSRM, który może logować zapytania. Zgody są osobne; można odmówić i korzystać z radaru/offline (jeśli pakiet).
- Dane lokalne (pakiet, biblioteka, tokeny QR, współrzędne) leżą w plikach/preferences w aplikacji; nie są szyfrowane przez apkę. W buildzie debug `run-as` może je czytać na urządzeniu; `allowBackup=false` wyłącza automatyczny backup Androida. Nie eksportuj sekretów; kopia nie zawiera kluczy drużyny/ESP32 ani logu GPS.
- Aplikacja nie robi zdjęć ani nie wysyła ich; brak AR/rozszerzenia obiektów. Nie zaobserwowano w kodzie ani w dokumentacji telemetrii/analytics; nie zakładaj dodatkowych przepływów danych poza tą instrukcją.

## 13. Źródła i licencje (skrót)

- Mapy: © OpenStreetMap contributors, licencja ODbL; serwer routingu FOSSGIS/OSRM; biblioteka osmdroid 6.1.20; ZXing (android-embedded 4.3.0) do skanowania QR. Licencje zależności trzeba zweryfikować/przekazać przy redystrybucji; repo nie ma centralnego `LICENSE`/`CREDITS` (znane ograniczenie L-03).
- Font Pixelify Sans: SIL OFL 1.1, tekst w `app/src/main/assets/OFL.txt` i `docs/FONT-LICENSES.md`; atrybucja w docs.
- Pełne źródła/atrybucja: `docs/P12.2-OFFLINE-IMPLEMENTATION.md`, `docs/P11-BACKUP-RESTORE.md`, `docs/FONT-LICENSES.md`, kod i manifest.

## 14. Ograniczenia i następne kroki

- Kandydat P11/P12 ma otwarte luki: runtime MBTiles, UI Studio/backup, migracja P7, błąd ustawień pozycja 4, profil trasy, brak stable podpisu/upgrade'u, P8/fizyczne. Pełna lista z statusami i dowodami: `KNOWN-LIMITATIONS.md` (L-01…L-23) i `EVIDENCE-MATRIX.md` (E-01…E-21).
- Plan P15: `P15-PLAN.md`. Nie ogłaszaj 1.0/stable/fizycznego PASS na podstawie tej instrukcji.
- Po poprawkach L-10/L-22 i testach P15 zaktualizuj tę instrukcję, noty wydania i rejestry; wersja/numer SHA/runu muszą być zgodne z artefaktem, który faktycznie instalujesz.