# Atlas wyprawy RPG

Baza lokalna eab0bc18a0a3708bba71a1041d9786a4f420ad17, gałąź p9/agent-rpg. Poprzedni [przebieg CI integracji](https://github.com/ZielonyUczen/Treasure-Quest-OS/actions/runs/50069519537) dotyczy f643b1c. CI zmian RPG pozostaje otwarte.

W menu wybierz „Przygoda testowa”, następnie „Ekwipunek”. Dotknięcie klucza lub skrzyni wyświetla ilustrację oraz warunek zdobycia. Klucze to wizualizacja trzech dotychczasowych fragmentów. Ich nazwy i kamienie są dekoracyjne. Wskazówki z aparatu pochodzą z InventoryState i są dostępne dopiero dla zdobytych fragmentów.

Mapa w demie odwzorowuje współrzędne symulacji. W plecaku terenowym i menu pokazuje umowną kolejność etapów. Do nawigacji służy oryginalna mapa GPS. Układ dwukolumnowy dema włącza się od 640 dp szerokości. Widok przedmiotu dzieli się na kolumny od 600 dp.

Grafikę expedition.png wygenerowano dla projektu przy użyciu OpenAI Image Generation. Jeden atlas 1536 × 1024 zawiera panoramę i cztery przedmioty. ExpeditionArt rysuje fragmenty atlasu oraz nakładkę postępu. Obraz referencyjny służył jako inspiracja stylistyczna.

Do dalszej weryfikacji pozostają testy terenowe, dostępność TalkBack i pełny przegląd palet. Edytor, biblioteka i pozostałe narzędzia zachowują wcześniejszy wygląd.

Weryfikacja lokalna na API 34 obejmowała 9/9 testów instrumentowanych, 128/128 JVM, lint 0 błędów i 56 ostrzeżeń oraz przegląd zrzutów w pionie i poziomie.
