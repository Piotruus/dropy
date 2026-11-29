# FirestarDrop
Paper 1.21.4 / Java 21. Komenda `/drop` otwiera GUI z kategoriami dropów.
Panel administracyjny: `/dropadmin` (OP), `/dropadmin reload`.
Edycja: wybierz menu -> item -> toggle, nazwa, lore, material, slot, CustomModelData. Zmiany zapisują się automatycznie w config.yml.
Dodawanie wpisu: `/dropadmin add <menu> <key> <MATERIAL>`.
Budowanie: `mvn clean package`; JAR `target/firestar-drop-1.0.0.jar`.
GitHub Actions buduje plik do Artifacts.
**StormItems:** konfiguracja pokazuje itemy jako material + CustomModelData (zgodnie z packiem). Pełne pobieranie natywnych itemów StormItems wymaga ich API / hooka i nie jest zgadywane.
