# P11.2 — wersjonowana kopia zapasowa i przywracanie danych (TQ-047)

Data: 2026-12-16. Gałąź: `p11/agent-a04`. Zakres: lokalna kopia/odtworzenie stanu gry
w aplikacji Android, bez eksportu sekretów i bez zmian w silniku gry.

## Cel i zakres

- Kompletna kopia: pakiet przygody, etap (0–4) i lokalne osiągnięcia (liczba zdobytych
  kluczy, liczba ukończonych przygód).
- Wersjonowany format, twarde limity rozmiaru, walidacja przed zapisem i przed
  przywróceniem, atomowy zapis z weryfikacją odczytu, potwierdzenie nadpisania
  przez użytkownika, testy roundtrip i błędnych danych.
- Nie dotyka: biblioteki snapshotów (`AdventureLibrary`, TQ-043–046), eksportu
  pojedynczego pakietu JSON, logu GPS, sesji drużyny, połączenia z ESP32.
- Silnik gry (`AdventureEngine`) pozostaje jedynym źródłem prawdy o etapie; kopia
  przywraca ten sam stan, który aktywnie zapisuje aplikacja (`pack` + `index`).

## Format kopii (formatVersion 1)

Plik: `application/json`, UTF-8, kompaktowy (bez wcięć).

```json
{
  "format": "treasure-quest-backup",
  "formatVersion": 1,
  "createdAt": "2026-12-16T13:00:00Z",
  "game": {
    "pack": { "...pakiet przygody, znormalizowany do schema_version 1.0..." },
    "stage": 2,
    "achievements": { "keys": 7, "completed": 3 }
  }
}
```

Zasady:

- ścisła allowlista: niedozwolone pole (`sessionKey`, `note` itp.) jest odrzucane,
  nie ignorowane — dzięki temu kopia nie może wstrzyknąć danych poza stanem gry;
- `pack` jest ponownie walidowany przez produkcyjny `AdventurePack.parse`
  (schemat, WGS84, 3 misje, promienie 10–80 m, znaczniki QR) i normalizowany do
  `schema_version` 1.0; stare pakiety 0.1–0.3 są migrowane przy zapisie;
- pakiety demo (`simulation_pixels`) są odrzucane — aktywna gra jest terenowa;
- etap musi być liczbą całkowitą 0–4; `keys` i `completed` są nieujemne i
  ≤ 100 000 000;
- cała kopia ≤ 4 000 000 bajtów; pojedynczy pakiet ≤ 1 000 000 bajtów
  (limit z `AdventurePack.MAX_BYTES`);
- przyszła wersja formatu (`formatVersion != 1`) jest odrzucana z jasnym komunikatem,
  a nie „naprawiana” — brak cichej utraty danych;
- brak pola `createdAt` lub niepoprawny JSON → odrzucenie.

Wersjonowanie: nie ma martylingu między wersjami 1 i 2 — nowa wersja wymaga nowego
kodu i testów migracji; świadome odrzucenie jest domyślnym zachowaniem.

## Atomowy zapis i weryfikacja (`BackupStore`)

Katalog prywatny aplikacji: `files/backup/`.

- `backup-current.json` — ostatnia udana kopia,
- `backup-previous.json` — kopia sprzed niej (bufor w razie problemu),
- `backup-*.tmp` — bufor zapisu, usuwany w każdym ścieżce wyjścia.

Kolejność operacji:

1. walidacja i canonicalizacja kopii (`BackupCodec.parse`),
2. zapis do pliku tymczasowego w tym samym katalogu + `FileChannel.force(true)`
   (fsync danych),
3. weryfikacja pliku tymczasowego (odczyt i porównanie z canonical),
4. przeniesienie `backup-current.json` → `backup-previous.json` (atomiczny rename),
5. przeniesienie tmp → `backup-current.json` (atomiczny rename),
6. ponowny odczyt i porównanie z zapisanym stanem; przy niezgodności rollback.

Błędy I/O: rollback przywraca poprzednią kopię; jeśli nie ma poprzedniej, śmieciowy
plik nie zostaje jako `backup-current.json`. Plik tymczasowy nigdy nie staje się
aktywny. Uszkodzony (nie-JSON) `backup-current.json` nie jest używany jako
poprzednia kopia — jest zastępowany przy następnej kopii.

Znane ograniczenia:

- wpis katalogu nie jest fsyncowany (Android nie udostępnia przenośnego fsync
  katalogu), więc utrata zasilania w milisekundowym oknie między dwoma rename'ami
  może zostawić tylko `backup-previous.json`; następny zapis naprawia stan;
- dane nie są szyfrowane (zgodnie z P7.3: lokalne dane nie są szyfrowane przez
  aplikację); `android:allowBackup="false"` wyłącza automatyczny backup Androida,
  kopia jest świadomą czynnością użytkownika;
- brak obsługi wersji 2 i brak migracji starszych kopii wielo-przyborniowych.

## Czego kopia nie zawiera (sekrety i dane wrażliwe)

- klucze sesji drużyny i kody zaproszeń (`TeamSession`, `TeamWire`),
- klucz prywatny połączenia z ESP32 (`CompanionLink`),
- dziennik GPS z współrzędnymi (`log`, eksport CSV),
- szkice Studio i demo (poza zakresem TQ-047),
- tokeny QR misji są częścią pakietu i przechodzą do kopii razem z grą — to dane
  scenariusza, nie poświadczenia konta; nie są nigdzie exportem poza pakietem.

Kopia nie zawiera też ustawień motywu, zgód i danych map; przywrócenie ustawia
wyłącznie pakiet, etap i osiągnięcia.

## Użycie w aplikacji

`Ustawienia → Kopia zapasowa danych` tworzy kopię (walidacja + atomowy zapis) i
proponuje zapis pliku przez systemowy selektor (SAF). `Ustawienia → Przywróć kopię
zapasową` wczytuje plik, waliduje, pokazuje skrócony podsumowanie (data, przygoda,
etap, osiągnięcia) i po potwierdzeniu zastępuje stan aktywny oraz zapisuje poprzednią
kopię jako `backup-previous.json`. Przywrócenie w trakcie sesji drużyny jest
zablokowane do czasu opuszczenia sesji.

Po przywróceniu aktywna gra i postęp zapisują się w preferencjach (`pack`, `index`),
a osiągnięcia w `quest-achievements`; GPS wznawia się poza menu.

## Testy automatyczne (JVM, bez Robolectry)

`BackupCodecTest` (19) i `BackupStoreTest` (12) — łącznie 31 nowych testów:

- roundtrip zapis/odczyt, canonicalizacja i idempotencja,
- migracja pakietu legacy 0.x do 1.0,
- odrzucenie: niepoprawne JSON, tablica, zbyt duża kopia, zła nazwa formatu,
  przyszła wersja, niedozwolone pole (top i w `game`), brak `createdAt`,
  etap -1/5/42, ujemne/zbyt duże osiągnięcia, niepoprawny pakiet, pakiet > 1 MB,
  pakiet demo, brak pakietu,
- atomowość: poprzednia kopia po drugim zapisie, odrzucenie złej kopii bez
  zmiany aktualnej, odczyt uszkodzonej kopii, zastąpienie uszkodzonej aktualnej,
  rollback gdy poprzednią nie da się usunąć (katalog), brak plików `.tmp` po
  sukcesie i po błędzie, przywrócenie zwraca zastąpioną kopię.

Ograniczenie: logika UI (wybór pliku SAF, dialog potwierdzenia, zapis stanu w
preferencjach) nie jest pokryta testem jednostkowym, bo wymaga Androida/Activity.
Testy instrumentowane/emulator nie były uruchamiane lokalnie.

## Weryfikacja ręczna / CI (po integracji)

- uruchom aplikację, zapisz grę do etapu 2, utwórz kopię i plik, przywróć po
  zmianie postępu; sprawdź etap, klucze i osiągnięcia,
- przywróć kopię z etapu 0 i 4 (finał), sprawdź stan HUD i ekranu wyniku,
- odrzuć zły plik (JSON, zła wersja, > 4 MB, obca treść) — komunikat, brak zmian,
- odwołaj selektor SAF — kopia ma pozostać w pamięci aplikacji,
- wyłącz zasilanie w oknie zapisu (jeśli możliwe) i sprawdź, że aktualna lub
  poprzednia kopia jest czytelna,
- po reinstalacji: kopia z pliku przywraca stan, ale nie dane spoza zakresu.

Wymagane: CI na zintegrowanym SHA (build/lint/unit + ewentualnie emulator), przegląd
A6 (storage/allowBackup/brak sekretów) i decyzja A0 o statusie TQ-047.