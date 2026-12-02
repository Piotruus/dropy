package pl.dropplugin;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DropAdminCommand implements TabExecutor {

    private static final List<String> SUBS = List.of(
            "help", "gui", "reload", "create", "delete", "list", "add", "remove", "chance",
            "title", "name", "seticon", "lore", "trigger", "type", "items", "give", "additem", "clear", "reset", "resetall", "removeheld");

    private final DropPlugin plugin;

    public DropAdminCommand(DropPlugin plugin) {
        this.plugin = plugin;
    }

    private DropManager m() {
        return plugin.manager();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender s, @NotNull Command cmd, @NotNull String label, @NotNull String[] a) {
        if (!s.hasPermission("drop.admin")) {
            plugin.send(s, plugin.msg("no-permission"));
            return true;
        }
        if (a.length == 0 || a[0].equalsIgnoreCase("gui")) {
            if (s instanceof Player p) plugin.menus().openAdminList(p);
            else help(s);
            return true;
        }

        switch (a[0].toLowerCase()) {
            case "help" -> help(s);

            case "reload" -> {
                plugin.reloadConfig();
                m().load();
                plugin.items().load();
                plugin.send(s, "<green>Przeładowano config, kategorie i przedmioty eventowe.");
            }

            case "create" -> {
                if (a.length < 3) {
                    plugin.send(s, "<red>Użycie: /dropadmin create [id] [BLOCK|MOB|BOSS|PLAYER|DISPLAY]");
                    return true;
                }
                String id = a[1].toLowerCase();
                if (!id.matches("[a-z0-9_-]+")) {
                    plugin.send(s, "<red>ID może zawierać tylko a-z, 0-9, _ i -");
                    return true;
                }
                if (m().get(id) != null) {
                    plugin.send(s, "<red>Kategoria o takim ID już istnieje.");
                    return true;
                }
                if (m().all().size() >= Menus.CAT_SLOTS.length) {
                    plugin.send(s, "<red>Maksymalnie " + Menus.CAT_SLOTS.length + " kategorii (limit miejsca w GUI).");
                    return true;
                }
                Category.Type t = parseType(a[2]);
                if (t == null) {
                    plugin.send(s, "<red>Nieznany typ. Dostępne: BLOCK, MOB, BOSS, PLAYER, DISPLAY");
                    return true;
                }
                Category c = new Category(id);
                c.type = t;
                c.title = "Drop - " + id;
                c.name = "<white>Drop - " + id;
                c.lore.add("<gray>» Dodatkowe <white>przedmioty<gray>, które możesz zdobywać!");
                c.lore.add("<green>» Kliknij, aby wyświetlić!");
                m().add(c);
                m().save();
                plugin.send(s, "<green>Utworzono kategorię <white>" + id + "<green>. Ustaw ikonę: /dropadmin seticon " + id);
            }

            case "delete" -> {
                Category c = cat(s, a, 1);
                if (c == null) return true;
                m().remove(c.id);
                m().save();
                plugin.send(s, "<green>Usunięto kategorię <white>" + c.id);
            }

            case "list" -> {
                Category c = cat(s, a, 1);
                if (c == null) return true;
                plugin.send(s, "<gold>Kategoria <white>" + c.id + " <gray>(typ: " + c.type + ", triggery: "
                        + (c.triggers.isEmpty() ? "-" : String.join(", ", c.triggers)) + ")");
                for (int i = 0; i < c.entries.size(); i++) {
                    DropEntry e = c.entries.get(i);
                    plugin.send(s, "<gray>" + (i + 1) + ". <white>" + e.item.getAmount() + "x " + e.item.getType()
                            + " <gray>- <yellow>" + Menus.fmt(e.chance) + (c.type == Category.Type.BOSS ? " (waga)" : "%"));
                }
            }

            case "add" -> {
                if (!(s instanceof Player p)) {
                    plugin.send(s, plugin.msg("only-player"));
                    return true;
                }
                Category c = cat(s, a, 1);
                if (c == null) return true;
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    plugin.send(s, "<red>Trzymaj przedmiot w ręce.");
                    return true;
                }
                double chance = plugin.getConfig().getDouble("default-chance", 10.0);
                if (a.length >= 3) {
                    chance = num(a[2]);
                    if (Double.isNaN(chance)) {
                        plugin.send(s, "<red>Szansa musi być liczbą.");
                        return true;
                    }
                }
                c.entries.add(new DropEntry(hand.clone(), clamp(chance)));
                m().save();
                plugin.send(s, "<green>Dodano przedmiot do <white>" + c.id + "<green> (szansa " + Menus.fmt(clamp(chance)) + ").");
            }

            case "remove" -> {
                Category c = cat(s, a, 1);
                if (c == null) return true;
                int idx = index(s, c, a, 2);
                if (idx < 0) return true;
                c.entries.remove(idx);
                m().save();
                plugin.send(s, "<green>Usunięto przedmiot #" + (idx + 1) + ".");
            }

            case "chance" -> {
                Category c = cat(s, a, 1);
                if (c == null) return true;
                int idx = index(s, c, a, 2);
                if (idx < 0) return true;
                double v = a.length >= 4 ? num(a[3]) : Double.NaN;
                if (Double.isNaN(v)) {
                    plugin.send(s, "<red>Użycie: /dropadmin chance [id] [nr] [szansa]");
                    return true;
                }
                c.entries.get(idx).chance = clamp(v);
                m().save();
                plugin.send(s, "<green>Ustawiono szansę na <yellow>" + Menus.fmt(clamp(v)) + "<green>.");
            }

            case "title" -> {
                Category c = cat(s, a, 1);
                if (c == null) return true;
                if (a.length < 3) {
                    plugin.send(s, "<red>Użycie: /dropadmin title [id] [tekst]");
                    return true;
                }
                c.title = String.join(" ", Arrays.copyOfRange(a, 2, a.length));
                m().save();
                plugin.send(s, "<green>Ustawiono tytuł GUI.");
            }

            case "name" -> {
                Category c = cat(s, a, 1);
                if (c == null) return true;
                if (a.length < 3) {
                    plugin.send(s, "<red>Użycie: /dropadmin name [id] [tekst MiniMessage]");
                    return true;
                }
                c.name = String.join(" ", Arrays.copyOfRange(a, 2, a.length));
                m().save();
                plugin.send(s, "<green>Ustawiono nazwę ikony: " + c.name);
            }

            case "seticon" -> {
                Category c = cat(s, a, 1);
                if (c == null) return true;
                Material mat = null;
                if (a.length >= 3) {
                    mat = Material.matchMaterial(a[2]);
                } else if (s instanceof Player p && !p.getInventory().getItemInMainHand().getType().isAir()) {
                    mat = p.getInventory().getItemInMainHand().getType();
                }
                if (mat == null || mat.isAir()) {
                    plugin.send(s, "<red>Podaj materiał lub trzymaj przedmiot w ręce.");
                    return true;
                }
                c.icon = mat;
                m().save();
                plugin.send(s, "<green>Ustawiono ikonę: <white>" + mat);
            }

            case "lore" -> {
                Category c = cat(s, a, 1);
                if (c == null) return true;
                if (a.length >= 3 && a[2].equalsIgnoreCase("clear")) {
                    c.lore.clear();
                    m().save();
                    plugin.send(s, "<green>Wyczyszczono opis.");
                } else if (a.length >= 4 && a[2].equalsIgnoreCase("add")) {
                    c.lore.add(String.join(" ", Arrays.copyOfRange(a, 3, a.length)));
                    m().save();
                    plugin.send(s, "<green>Dodano linię opisu.");
                } else {
                    plugin.send(s, "<red>Użycie: /dropadmin lore [id] add [tekst] | /dropadmin lore [id] clear");
                }
            }

            case "trigger" -> {
                Category c = cat(s, a, 1);
                if (c == null) return true;
                if (a.length < 4) {
                    plugin.send(s, "<red>Użycie: /dropadmin trigger [id] add|remove [MATERIAŁ lub TYP_MOBA]");
                    return true;
                }
                String v = a[3].toUpperCase();
                if (a[2].equalsIgnoreCase("add")) {
                    if (!c.triggers.contains(v)) c.triggers.add(v);
                    plugin.send(s, "<green>Dodano trigger <white>" + v);
                } else if (a[2].equalsIgnoreCase("remove")) {
                    c.triggers.remove(v);
                    plugin.send(s, "<green>Usunięto trigger <white>" + v);
                } else {
                    plugin.send(s, "<red>Użyj add lub remove.");
                    return true;
                }
                m().save();
            }

            case "type" -> {
                Category c = cat(s, a, 1);
                if (c == null) return true;
                Category.Type t = a.length >= 3 ? parseType(a[2]) : null;
                if (t == null) {
                    plugin.send(s, "<red>Użycie: /dropadmin type [id] [BLOCK|MOB|BOSS|PLAYER|DISPLAY]");
                    return true;
                }
                c.type = t;
                m().save();
                plugin.send(s, "<green>Ustawiono typ: <white>" + t);
            }

            case "items" -> {
                if (s instanceof Player p) plugin.menus().openEvents(p, true);
                else plugin.send(s, plugin.msg("only-player"));
            }

            case "give" -> {
                if (a.length < 2) {
                    plugin.send(s, "<red>Użycie: /dropadmin give [przedmiot] (ilość) (gracz)");
                    return true;
                }
                if (plugin.items().get(a[1]) == null) {
                    plugin.send(s, "<red>Nie ma przedmiotu <white>" + a[1] + "<red>. Dostępne: " + String.join(", ", plugin.items().ids()));
                    return true;
                }
                int amount = 1;
                if (a.length >= 3) {
                    double d = num(a[2]);
                    if (Double.isNaN(d) || d < 1) {
                        plugin.send(s, "<red>Ilość musi być liczbą większą od 0.");
                        return true;
                    }
                    amount = (int) d;
                }
                Player target = null;
                if (a.length >= 4) target = org.bukkit.Bukkit.getPlayerExact(a[3]);
                else if (s instanceof Player p) target = p;
                if (target == null) {
                    plugin.send(s, "<red>Nie znaleziono gracza.");
                    return true;
                }
                ItemStack it = plugin.items().build(a[1], amount);
                for (ItemStack rest : target.getInventory().addItem(it).values()) {
                    target.getWorld().dropItemNaturally(target.getLocation(), rest);
                }
                plugin.send(s, "<green>Dano <white>" + amount + "x " + a[1] + "<green> graczowi <white>" + target.getName());
            }

            case "additem" -> {
                if (a.length < 3) {
                    plugin.send(s, "<red>Użycie: /dropadmin additem [kategoria] [przedmiot] (szansa)");
                    return true;
                }
                Category c = cat(s, a, 1);
                if (c == null) return true;
                ItemStack it = plugin.items().build(a[2], 1);
                if (it == null) {
                    plugin.send(s, "<red>Nie ma przedmiotu <white>" + a[2] + "<red>. Dostępne: " + String.join(", ", plugin.items().ids()));
                    return true;
                }
                double chance = plugin.getConfig().getDouble("default-chance", 10.0);
                if (a.length >= 4) {
                    chance = num(a[3]);
                    if (Double.isNaN(chance)) {
                        plugin.send(s, "<red>Szansa musi być liczbą.");
                        return true;
                    }
                }
                c.entries.add(new DropEntry(it, clamp(chance)));
                m().save();
                plugin.send(s, "<green>Dodano <white>" + a[2] + "<green> do <white>" + c.id + "<green> (szansa " + Menus.fmt(clamp(chance)) + ").");
            }

            case "removeheld" -> {
                if (!(s instanceof Player p)) {
                    plugin.send(s, plugin.msg("only-player"));
                    return true;
                }
                Category c = cat(s, a, 1);
                if (c == null) return true;
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    plugin.send(s, "<red>Trzymaj w ręce przedmiot, który chcesz usunąć z dropu.");
                    return true;
                }
                ItemStack probe = hand.clone();
                int before = c.entries.size();
                c.entries.removeIf(e -> {
                    ItemStack x = e.item.clone();
                    x.setAmount(1);
                    probe.setAmount(1);
                    return x.isSimilar(probe);
                });
                int removed = before - c.entries.size();
                if (removed == 0) {
                    plugin.send(s, "<red>Tego przedmiotu nie ma w dropie kategorii <white>" + c.id);
                } else {
                    m().save();
                    plugin.send(s, "<green>Usunięto z <white>" + c.id + "<green> wpisów: <white>" + removed);
                }
            }

            case "clear" -> {
                Category c = cat(s, a, 1);
                if (c == null) return true;
                if (!confirmed(a, 2)) {
                    plugin.send(s, "<red>To usunie <white>" + c.entries.size() + "<red> przedmiotów z <white>" + c.id
                            + "<red>. Potwierdź: <yellow>/dropadmin clear " + c.id + " confirm");
                    return true;
                }
                int n = m().clearEntries(c);
                plugin.send(s, "<green>Wyczyszczono <white>" + c.id + "<green> (usunięto " + n + " przedmiotów). Kopia: categories.yml.bak");
            }

            case "reset" -> {
                Category c = cat(s, a, 1);
                if (c == null) return true;
                if (!confirmed(a, 2)) {
                    plugin.send(s, "<red>To przywróci kategorię <white>" + c.id + "<red> do ustawień domyślnych i usunie jej przedmioty. "
                            + "Potwierdź: <yellow>/dropadmin reset " + c.id + " confirm");
                    return true;
                }
                if (m().resetToDefault(c.id)) {
                    plugin.send(s, "<green>Zresetowano kategorię <white>" + c.id + "<green>. Kopia: categories.yml.bak");
                } else {
                    plugin.send(s, "<red>Kategoria <white>" + c.id + "<red> nie ma wersji domyślnej (jest własna). Użyj /dropadmin clear lub delete.");
                }
            }

            case "resetall" -> {
                if (!confirmed(a, 1)) {
                    plugin.send(s, "<red>To przywróci WSZYSTKIE kategorie do domyślnych (własne zostaną usunięte, przedmioty też). "
                            + "Potwierdź: <yellow>/dropadmin resetall confirm");
                    return true;
                }
                if (m().resetAll()) plugin.send(s, "<green>Zresetowano cały drop. Kopia: categories.yml.bak");
                else plugin.send(s, "<red>Nie udało się wczytać domyślnych kategorii.");
            }

            default -> help(s);
        }
        return true;
    }

    // ---------------------------------------------------------------- helpers

    private void help(CommandSender s) {
        String[] lines = {
                "<gold><bold>Drop - panel admina",
                "<yellow>/dropadmin <gray>- otwiera GUI edycji",
                "<yellow>/dropadmin create [id] [typ] <gray>- nowa kategoria",
                "<yellow>/dropadmin delete [id] <gray>- usuwa kategorię",
                "<yellow>/dropadmin list [id] <gray>- lista przedmiotów",
                "<yellow>/dropadmin add [id] (szansa) <gray>- dodaje przedmiot z ręki",
                "<yellow>/dropadmin remove [id] [nr] <gray>- usuwa przedmiot",
                "<yellow>/dropadmin chance [id] [nr] [szansa] <gray>- zmienia szansę",
                "<yellow>/dropadmin title [id] [tekst] <gray>- tytuł GUI",
                "<yellow>/dropadmin name [id] [tekst] <gray>- nazwa ikony (MiniMessage)",
                "<yellow>/dropadmin seticon [id] (materiał) <gray>- ikona kategorii",
                "<yellow>/dropadmin lore [id] add [tekst] | clear <gray>- opis ikony",
                "<yellow>/dropadmin trigger [id] add|remove [wartość] <gray>- bloki/moby",
                "<yellow>/dropadmin type [id] [typ] <gray>- zmiana typu",
                "<yellow>/dropadmin removeheld [id] <gray>- usuwa z dropu przedmiot trzymany w ręce",
                "<yellow>/dropadmin clear [id] confirm <gray>- usuwa WSZYSTKIE przedmioty z kategorii",
                "<yellow>/dropadmin reset [id] confirm <gray>- przywraca kategorię do domyślnej",
                "<yellow>/dropadmin resetall confirm <gray>- resetuje cały drop (z kopią zapasową)",
                "<yellow>/dropadmin items <gray>- GUI z przedmiotami eventowymi",
                "<yellow>/dropadmin give [przedmiot] (ilość) (gracz) <gray>- daje przedmiot eventowy",
                "<yellow>/dropadmin additem [kategoria] [przedmiot] (szansa) <gray>- dodaje przedmiot eventowy do dropu",
                "<yellow>/dropadmin reload <gray>- przeładowanie",
                "<gray>Typy: BLOCK, MOB, BOSS (TOP 1 = 1 losowa nagroda, szansa = waga), PLAYER, DISPLAY"
        };
        for (String l : lines) s.sendMessage(net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(l));
    }

    private boolean confirmed(String[] a, int pos) {
        return a.length > pos && a[pos].equalsIgnoreCase("confirm");
    }

    private Category cat(CommandSender s, String[] a, int pos) {
        if (a.length <= pos) {
            plugin.send(s, "<red>Podaj ID kategorii. Zobacz /dropadmin help");
            return null;
        }
        Category c = m().get(a[pos]);
        if (c == null) plugin.send(s, "<red>Nie ma kategorii <white>" + a[pos]);
        return c;
    }

    private int index(CommandSender s, Category c, String[] a, int pos) {
        if (a.length <= pos) {
            plugin.send(s, "<red>Podaj numer przedmiotu (zobacz /dropadmin list).");
            return -1;
        }
        double d = num(a[pos]);
        int idx = Double.isNaN(d) ? -1 : (int) d - 1;
        if (idx < 0 || idx >= c.entries.size()) {
            plugin.send(s, "<red>Nieprawidłowy numer przedmiotu.");
            return -1;
        }
        return idx;
    }

    private double num(String s) {
        try {
            return Double.parseDouble(s.replace(',', '.'));
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private double clamp(double v) {
        return Math.max(0.01, Math.min(100.0, v));
    }

    private Category.Type parseType(String s) {
        try {
            return Category.Type.valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- tab

    @Override
    public List<String> onTabComplete(@NotNull CommandSender s, @NotNull Command cmd, @NotNull String label, @NotNull String[] a) {
        List<String> out = new ArrayList<>();
        if (!s.hasPermission("drop.admin")) return out;
        if (a.length == 1) {
            for (String sub : SUBS) if (sub.startsWith(a[0].toLowerCase())) out.add(sub);
        } else if (a.length == 2 && a[0].equalsIgnoreCase("give")) {
            for (String id : plugin.items().ids()) if (id.startsWith(a[1].toLowerCase())) out.add(id);
        } else if (a.length == 2 && a[0].equalsIgnoreCase("resetall")) {
            out.add("confirm");
        } else if (a.length == 2 && !List.of("help", "gui", "reload", "create", "items").contains(a[0].toLowerCase())) {
            for (Category c : m().all()) if (c.id.startsWith(a[1].toLowerCase())) out.add(c.id);
        } else if (a.length == 3) {
            String sub = a[0].toLowerCase();
            if (sub.equals("create") || sub.equals("type")) {
                for (Category.Type t : Category.Type.values()) out.add(t.name());
            } else if (sub.equals("trigger")) {
                out.addAll(List.of("add", "remove"));
            } else if (sub.equals("lore")) {
                out.addAll(List.of("add", "clear"));
            } else if (sub.equals("clear") || sub.equals("reset")) {
                out.add("confirm");
            } else if (sub.equals("additem")) {
                for (String id : plugin.items().ids()) if (id.startsWith(a[2].toLowerCase())) out.add(id);
            }
        }
        return out;
    }
}
