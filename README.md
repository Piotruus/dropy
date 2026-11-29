# FirestarDrop
Paper 1.21.4 / Java 21. Komenda `/drop` otwiera GUI z kategoriami dropów.
Panel administracyjny: `/dropadmin` (OP), `/dropadmin reload`.
Edycja: wybierz menu -> item -> toggle, nazwa, lore, material, slot, CustomModelData. Zmiany zapisują się automatycznie w config.yml.
Dodawanie wpisu: `/dropadmin add <menu> <key> <MATERIAL>`.
Budowanie: `mvn clean package`; JAR `target/firestar-drop-1.0.0.jar`.
GitHub Actions buduje plik do Artifacts.
**StormItems:** konfiguracja pokazuje itemy jako material + CustomModelData (zgodnie z packiem). Pełne pobieranie natywnych itemów StormItems wymaga ich API / hooka i nie jest zgadywane.

## Dodawanie itemów z GUI (nowa funkcja)

1. Wejdź na serwer i wpisz `/dropadmin`.
2. Kliknij menu, do którego chcesz dodać przedmioty.
3. Kliknij zielony przycisk **Dodaj item z ekwipunku**.
4. Przenieś itemy ze swojego ekwipunku do pustych slotów nowego okna (możesz też przeciągać).
5. Zamknij okno — plugin zapisze itemy do `plugins/FirestarDrop/config.yml`.
6. Otwórz ponownie `/dropadmin`, aby edytować ich slot, nazwę, lore i CustomModelData.

Dodane przedmioty są zapisywane jako ItemStack w konfiguracji, a podstawowe pola (material, name, lore, custom-model-data) również są zapisane do czytelnej edycji.
