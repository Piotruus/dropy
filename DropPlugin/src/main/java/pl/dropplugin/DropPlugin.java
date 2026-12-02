package pl.dropplugin;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public class DropPlugin extends JavaPlugin {

    private DropManager manager;
    private Menus menus;
    private ItemManager items;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        manager = new DropManager(this);
        manager.load();
        items = new ItemManager(this);
        items.load();
        menus = new Menus(this);

        getCommand("drop").setExecutor(new DropCommand(this));
        DropAdminCommand admin = new DropAdminCommand(this);
        getCommand("dropadmin").setExecutor(admin);
        getCommand("dropadmin").setTabCompleter(admin);

        getCommand("eventowki").setExecutor(new EventCommand(this));

        getServer().getPluginManager().registerEvents(new GuiListener(this), this);
        getServer().getPluginManager().registerEvents(new EventItemListener(this), this);
        getServer().getPluginManager().registerEvents(new StormItemyHook(this), this);
        getServer().getPluginManager().registerEvents(new DropListener(this), this);

        getLogger().info("Wczytano kategorii dropu: " + manager.all().size() + ", przedmiotów eventowych: " + items.all().size());
    }

    @Override
    public void onDisable() {
        if (manager != null) manager.save();
    }

    public DropManager manager() { return manager; }

    public Menus menus() { return menus; }

    public ItemManager items() { return items; }

    public String msg(String key) {
        return getConfig().getString("messages." + key, key);
    }

    /** Wysyła wiadomość w formacie MiniMessage z prefixem. */
    public void send(CommandSender to, String miniMessage) {
        to.sendMessage(MiniMessage.miniMessage().deserialize(getConfig().getString("messages.prefix", "") + miniMessage));
    }
}
