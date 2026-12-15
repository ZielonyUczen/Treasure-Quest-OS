# P4.2 – GitHub i Android CI

1. Rozpakuj archiwum na Windows. Jeśli brakuje Git lub GitHub CLI, użyj `winget install --id Git.Git -e` i `winget install --id GitHub.cli -e`; otwórz nowe okno PowerShell.
2. Jeżeli Git nie ma skonfigurowanej tożsamości, ustaw `git config --global user.name "Twoje imie"` i `git config --global user.email "Twoj e-mail lub GitHub noreply"`.
3. W katalogu zawierającym ten plik uruchom `powershell -NoProfile -ExecutionPolicy Bypass -File .\publish-github.ps1`. Zaloguj się przez oficjalną stronę GitHub, jeśli CLI poprosi. Jeżeli istniejące uwierzytelnienie nie ma prawa zapisu workflow, wykonaj `gh auth refresh -h github.com -s workflow` przed publikacją. Nie przesyłaj tokenów w czacie.
4. Skrypt tworzy nowe prywatne repozytorium `Treasure-Quest-OS` i publikuje kod na `main`. Nie nadpisuje istniejącego repozytorium. Jeśli publikacja nie powiedzie się po utworzeniu lokalnego repozytorium, sprawdź `git status`, `git remote -v` i stan zdalnego repo przed ponownym działaniem.
5. W GitHub → Actions → Treasure Quest Android APK wybierz wykonanie uruchomione przez push. Workflow automatycznie konfiguruje JDK 17, Android SDK API 35, Build Tools 34.0.0, Platform Tools i Gradle 8.9, wykonuje testy GPS, kompiluje APK, uruchamia lint i weryfikuje podpis. Jeżeli Actions nie jest włączone, włącz je w ustawieniach repozytorium i uruchom workflow ręcznie.
6. Po zielonym wyniku pobierz artefakt `Treasure-Quest-P4.2-debug`, rozpakuj ZIP i zainstaluj APK na własnym telefonie. Do instalacji można użyć ADB lub systemowego instalatora Android. Nie wyłączaj Play Protect.

GitHub Actions dla prywatnych repozytoriów podlega limitom planu; sprawdź dostępne minuty. Android SDK nie musi być zainstalowane lokalnie do kompilacji w GitHub Actions. Lokalna kompilacja jest nadal dostępna przez `build-windows.ps1` po instalacji wymagań z README. Nie uruchomiono jeszcze workflow ani skryptu PowerShell w Windows; pakiet nie zawiera APK.
