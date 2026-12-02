package pl.dropplugin;

import com.destroystokyo.paper.event.server.AsyncTabCompleteEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Integracja z pluginem STORMITEMY (bez ingerencji w jego plik .jar):
 * komenda /stormitemy giveItem <id> działa też dla przedmiotów z items.yml tego pluginu
 * (np. fragment_withera, zloty_bilet, kamien_kowalski), razem z podpowiedziami TAB.
 * Przedmioty, które STORMITEMY ma samo (np. kosa), są pomijane (config: stormitemy-hook.skip-ids).
 */
public class StormItemyHook implements Listener {

    private static final Set<String> ALIASES = Set.of(
            "stormitemy", "si", "stormi",
            "stormitemy:stormitemy", "stormitemy:si", "stormitemy:stormi");

    private final DropPlugin plugin;

    public StormItemyHook(DropPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("stormitemy-hook.enabled", true);
    }

    private boolean ours(String id) {
        return plugin.items().get(id) != null
                && !plugin.getConfig().getStringList("stormitemy-hook.skip-ids").contains(id.toLowerCase());
    }

    // ---------------------------------------------------------------- komendy

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent e) {
        if (!enabled() || !e.getMessage().startsWith("/")) return;
        String[] a = e.getMessage().substring(1).trim().split("\\s+");
        if (handle(e.getPlayer(), a)) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onConsoleCommand(ServerCommandEvent e) {
        if (!enabled()) return;
        String cmd = e.getCommand().startsWith("/") ? e.getCommand().substring(1) : e.getCommand();
        String[] a = cmd.trim().split("\\s+");
        if (handle(e.getSender(), a)) e.setCancelled(true);
    }

    /** @return true jeśli komenda została obsłużona przez ten plugin. */
    private boolean handle(CommandSender s, String[] a) {
        if (a.length < 3 || !ALIASES.contains(a[0].toLowerCase()) || !a[1].equalsIgnoreCase("giveItem")) return false;
        String id = a[2].toLowerCase();
        if (!ours(id)) return false;
        // bez uprawnień zostawiamy komendę STORMITEMY (pokaże swój komunikat)
        if (!s.hasPermission("stormitemy.admin")) return false;

        int amount = 1;
        if (a.length >= 4) {
            try {
                amount = Math.max(1, Integer.parseInt(a[3]));
            } catch (NumberFormatException ex) {
                plugin.send(s, "<red>Ilość musi być liczbą.");
                return true;
            }
        }
        Player target = a.length >= 5 ? Bukkit.getPlayerExact(a[4]) : (s instanceof Player p ? p : null);
        if (target == null) {
            plugin.send(s, "<red>Nie znaleziono gracza.");
            return true;
        }
        ItemStack it = plugin.items().build(id, amount);
        for (ItemStack rest : target.getInventory().addItem(it).values()) {
            target.getWorld().dropItemNaturally(target.getLocation(), rest);
        }
        plugin.send(s, "<green>Dano <white>" + amount + "x " + id + "<green> graczowi <white>" + target.getName());
        return true;
    }

    // ---------------------------------------------------------------- TAB

    @EventHandler
    public void onTab(AsyncTabCompleteEvent e) {
        if (!enabled() || !e.isCommand() || !e.getSender().hasPermission("stormitemy.admin")) return;
        String buf = e.getBuffer();
        if (!buf.startsWith("/")) return;
        String[] a = buf.substring(1).split(" ", -1);
        if (a.length != 3 || !ALIASES.contains(a[0].toLowerCase()) || !a[1].equalsIgnoreCase("giveItem")) return;

        List<String> out = new ArrayList<>(e.getCompletions());
        for (String id : new ArrayList<>(plugin.items().ids())) {
            if (ours(id) && id.startsWith(a[2].toLowerCase()) && !out.contains(id)) out.add(id);
        }
        e.setCompletions(out);
    }
}
