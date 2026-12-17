# Treasure Quest 3D · Expedition 1.7.0

[Aktualna instrukcja, zapis i dane mapy REDACTED](HARP.md). Poniżej znajduje się opis wcześniejszej wersji.

# Zaginione Królestwo · Android 3D

Gałąź lokalna p9/agent-integrated-3d zawiera main, p11p12/integration, obie gałęzie architektury, agent-3d-prototype, historię P7/P8/P9 i lokalny interfejs RPG. ARCH-01 obsługuje ustawienia, ARCH-02 zarządza ekranami, oba testy wersji pozostały aktywne. Oryginalne gałęzie są zachowane.

Gradle 8.10.2, JDK 21, SDK 35. Polecenie budowania wraz z kontrolą jakości to gradle assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug. Etap stageGameAssets pobiera scenę z game3d. Godot 4.4.1 z Maven Central uruchamia main.tscn w prywatnej aktywności :kingdom. Aplikacja nie wymaga pobierania paczek OBB. Wyłączono usługę pobierania oraz zawężono wyjątek lint do odwołania z nieużywanego SystemFacade tej biblioteki. Nie dodano uprawnienia powiadomień. Licencje Godot są w assets.

Testy lokalne 17.12.2026 obejmują 128/128 JVM i 11/11 instrumentowanych na API 34. Lint 0 błędów i 62 ostrzeżenia. Osobno sprawdzono dotykiem w emulatorze z GPU host drogę od menu przez błędną odpowiedź (0/3), wszystkie trzy kapliczki i skrzynię (3/3). Wcześniejszy build sprawdzono także pod kątem restartu. Wymagany sprawny OpenGL ES 3. Programowy SwiftShader na tym emulatorze nie zlinkował shaderów przy limicie uniformów. Logi Godot zgłaszają brak project.binary i pamięci podręcznej klas podczas ładowania projektu tekstowego. Scena działa z project.godot i jawnymi preload.

To wersja testowa. Otwarte pozostają CI dla tego scalenia, fizyczny telefon, wydajność, końcowa grafika, zapis 3D i kolejne światy. Testy sprzętowe oraz wydanie stabilne pozostają odłożone. Starsze dokumenty w docs opisują stan sprzed integracji.
