package pl.dropplugin;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** /eventowki - podgląd wszystkich przedmiotów eventowych. */
public class EventCommand implements CommandExecutor {

    private final DropPlugin plugin;

    public EventCommand(DropPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender s, @NotNull Command cmd, @NotNull String label, @NotNull String[] a) {
        if (!(s instanceof Player p)) {
            plugin.send(s, plugin.msg("only-player"));
            return true;
        }
        if (!p.hasPermission("drop.use")) {
            plugin.send(p, plugin.msg("no-permission"));
            return true;
        }
        plugin.menus().openEvents(p, false);
        return true;
    }
}
