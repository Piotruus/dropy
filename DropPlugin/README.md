# DropPlugin

Konfigurowalny plugin na drop z GUI dla **Paper 1.21.x** (Java 21).

## Komendy
| Komenda | Opis | Uprawnienie |
|---|---|---|
| `/drop [kategoria]` | Otwiera GUI z dropami | `drop.use` |
| `/dropadmin` | Panel admina (GUI edycji) | `drop.admin` |
| `/dropadmin help` | Lista wszystkich komend admina | `drop.admin` |

## Usuwanie i reset dropu
- `/dropadmin remove <kategoria> <nr>` – usuwa jeden przedmiot (numer z `/dropadmin list`)
- `/dropadmin removeheld <kategoria>` – usuwa z dropu przedmiot trzymany w ręce
- `/dropadmin clear <kategoria> confirm` – usuwa wszystkie przedmioty z kategorii
- `/dropadmin reset <kategoria> confirm` – przywraca kategorię do wersji domyślnej
- `/dropadmin resetall confirm` – resetuje cały drop
Przed `clear`/`reset`/`resetall` powstaje kopia `categories.yml.bak`.

## Eventówki
Przedmioty eventowe są w `items.yml` (domyślnie: Fragment withera, Złoty bilet, Kamień kowalski, Kosa).
- `/eventowki` – podgląd dla graczy
- `/dropadmin items` – GUI admina (klik = weź przedmiot)
- `/dropadmin give <przedmiot> [ilość] [gracz]`
- `/dropadmin additem <kategoria> <przedmiot> [szansa]` – dodaje do dropu
- Kosa: uderzenie co 60 s nakłada oślepienie i ciemność (konfigurowalne w `items.yml`)

## Integracja ze STORMITEMY
Plugin nie modyfikuje STORMITEMY. Dodaje za to obsługę komendy `/stormitemy giveItem <id>` (aliasy `/si`, `/stormi`)
dla przedmiotów z `items.yml`: `fragment_withera`, `zloty_bilet`, `kamien_kowalski` (razem z podpowiedziami TAB).
`kosa` ma już STORMITEMY, więc jest pomijana (`stormitemy-hook.skip-ids`).

## Typy kategorii
- `BLOCK` – drop przy kopaniu bloków (triggery = materiały)
- `MOB` – drop przy zabiciu moba (triggery = typy mobów)
- `BOSS` – TOP 1 w obrażeniach dostaje 1 losową nagrodę (szansa = waga)
- `PLAYER` – drop przy zabiciu gracza
- `DISPLAY` – tylko wyświetlanie w GUI

## Edycja w GUI
`/dropadmin` → kliknij kategorię → kliknij przedmiot w swoim ekwipunku, aby go dodać.
LPM/PPM ±1, Shift+LPM/PPM ±10, Q usuwa.

## Budowanie
```
mvn package
```
Plik: `target/DropPlugin.jar`. Przy pushu na GitHub buduje go też GitHub Actions (zakładka Actions → Artifacts).

## Konfiguracja
- `plugins/DropPlugin/config.yml` – wiadomości, domyślna szansa
- `plugins/DropPlugin/categories.yml` – kategorie i przedmioty (zarządzane przez `/dropadmin`)
