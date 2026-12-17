# Treasure Quest 3D — Game Design Document

Wersja: 0.1 (G3D-00) · Data: 17.12.2026

## Wizja
Kompletna przygoda fantasy RPG w trzeciej osobie: średniowieczne królestwo, zaklęte lasy, ruiny, wyspy i zamarznięte królestwa. Kinematyczna narracja, interaktywna mapa, pergaminowe karty i ekwipunek siatkowy.

## Filarzy
1. Przygoda z czytelnym celem i nagrodą.
2. Świat, który można eksplorować i rozumieć (mapa, kompas, dystans).
3. Interfejs AAA, ale czytelny na telefonie.
4. Offline-first; GPS jest tylko trybem terenowym i nigdy nie jest jedynym autorytatorem wirtualnej rozgrywki.

## Światy (MODUŁY)
- WORLD-01 Enchanted Forest — zaklęty las, wodospady, kapliczki, jaskinie.
- WORLD-02 Forgotten Ruins — świątynie, mechanizmy, mosty, podziemia.
- WORLD-03 Pirate Island — plaże, statki, wraki, skarby.
- WORLD-04 Frozen Kingdom — snowy góry, lodowate jaskinie, zamki.
- WORLD-05 Desert Kingdom — piramidy, miasta, grobowce, oazy.
- WORLD-06 Lost Castle — zamek, komnaty, biblioteka, finał.

Priorytet: WORLD-01 jako pierwsza kompletna, grawalna przygoda.

## Tryby
- MODE-01 Virtual Adventure — 3D bez GPS (domyślny prototyp).
- MODE-02 GPS Adventure — rzeczywiste terenowe zadania; Android autoryzuje misję.
- MODE-03 Hybrid — wydarzenia terenowe wpływają na stan wirtualny.
- MODE-04 Multiplayer — architektura, nie implementacja w tej fazie.
- MODE-05 Creative Studio — edytor i walidacja scenariuszy.

## Pętla rozgrywki
Wybór świata → cel/trasa → eksploracja → interakcja → zagadka/dialog → nagroda/klucz → ekwipunek → dalszy cel → ukończenie/odblokowanie.

## Systemy
Character Controller, TPP camera, animation state machine, collision, interaction, quest engine, dialogue, inventory/equipment, item database, rewards, achievements, save/load, audio, weather/day-night, particles, NPC navigation, scene streaming, localization, GPS integration, multiplayer architecture.

## Zakres obecny
G3D-00/01: audyt, środowisko, weryfikacja prototypu G3D-01 (3D las, gracz, kamera, 3 zagadki, skrzynia) i częściowy G3D-04 (design system + main menu). Brak zapisu, GPS, audio, animacji postaci i pełnej ścieżki fabularnej.

## Poza zakresem tej fazy
Multiplayer, GPS/hardware, pełny Studio 3D, wydanie 1.0. Odłożone P8/P10/P13/P14 pozostają odłożone.
