package pl.dropplugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;

import java.io.File;
import java.util.*;

/** Wczytuje przedmioty eventowe z items.yml i tworzy z nich ItemStacki. */
public class ItemManager {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&').hexColors().useUnusualXRepeatedCharacterHexFormat().build();

    private static final Map<String, String> ENCHANT_ALIASES = Map.of(
            "durability", "unbreaking",
            "damage_all", "sharpness",
            "arrow_damage", "power",
            "dig_speed", "efficiency",
            "loot_bonus_mobs", "looting",
            "loot_bonus_blocks", "fortune");

    private final DropPlugin plugin;
    private final File file;
    private final NamespacedKey key;
    private final Map<String, EventItem> items = new LinkedHashMap<>();

    public ItemManager(DropPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "items.yml");
        this.key = new NamespacedKey(plugin, "event_item");
    }

    // ---------------------------------------------------------------- load

    public void load() {
        if (!file.exists()) plugin.saveResource("items.yml", false);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        items.clear();

        ConfigurationSection root = y.getConfigurationSection("items");
        if (root == null) return;

        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) continue;

            EventItem e = new EventItem(id.toLowerCase());
            Material mat = Material.matchMaterial(s.getString("material", "STONE"));
            e.material = mat == null ? Material.STONE : mat;
            e.name = s.getString("name", "&f" + id);
            e.lore = new ArrayList<>(s.getStringList("lore"));
            if (s.contains("custom-model-data")) e.customModelData = s.getInt("custom-model-data");
            e.glow = s.getBoolean("glow", false);
            e.unbreakable = s.getBoolean("unbreakable", false);
            e.flags = new ArrayList<>(s.getStringList("flags"));

            for (String en : s.getStringList("enchantments")) {
                String[] p = en.split(":");
                int lvl = 1;
                if (p.length > 1) {
                    try {
                        lvl = Integer.parseInt(p[1].trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
                e.enchantments.put(p[0].trim().toLowerCase(), lvl);
            }

            ConfigurationSection ab = s.getConfigurationSection("ability");
            if (ab != null) {
                e.abilityType = ab.getString("type", "NONE").toUpperCase();
                e.cooldown = ab.getInt("cooldown", 0);
                e.attackerMessage = ab.getString("attacker-message", "");
                e.victimMessage = ab.getString("victim-message", "");
                for (String ef : ab.getStringList("effects")) {
                    // format: TYP:sekundy:poziom(od 0)
                    String[] p = ef.split(":");
                    PotionEffectType t = PotionEffectType.getByKey(NamespacedKey.minecraft(p[0].trim().toLowerCase()));
                    if (t == null) {
                        plugin.getLogger().warning("items.yml: nieznany efekt '" + p[0] + "' w " + id);
                        continue;
                    }
                    int sec = p.length > 1 ? parseInt(p[1], 5) : 5;
                    int amp = p.length > 2 ? parseInt(p[2], 0) : 0;
                    e.effects.add(new EventItem.EffectSpec(t, sec * 20, amp));
                }
            }
            items.put(e.id, e);
        }
    }

    private int parseInt(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException ex) {
            return def;
        }
    }

    // ---------------------------------------------------------------- access

    public Collection<EventItem> all() {
        return items.values();
    }

    public Set<String> ids() {
        return items.keySet();
    }

    public EventItem get(String id) {
        return id == null ? null : items.get(id.toLowerCase());
    }

    /** Zwraca ID przedmiotu eventowego z ItemStacka (albo null). */
    public String idOf(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    public static Component legacy(String s) {
        return LEGACY.deserialize(s).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    // ---------------------------------------------------------------- build

    public ItemStack build(String id, int amount) {
        EventItem e = get(id);
        if (e == null) return null;

        ItemStack it = new ItemStack(e.material, Math.max(1, amount));
        it.editMeta(meta -> {
            meta.displayName(legacy(e.name));
            List<Component> lore = new ArrayList<>();
            for (String l : e.lore) lore.add(legacy(l));
            meta.lore(lore);

            if (e.customModelData != null) meta.setCustomModelData(e.customModelData);
            if (e.glow) meta.setEnchantmentGlintOverride(true);
            meta.setUnbreakable(e.unbreakable);

            for (Map.Entry<String, Integer> en : e.enchantments.entrySet()) {
                String name = ENCHANT_ALIASES.getOrDefault(en.getKey(), en.getKey());
                Enchantment ench = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(name));
                if (ench != null) meta.addEnchant(ench, en.getValue(), true);
            }
            for (String f : e.flags) {
                try {
                    meta.addItemFlags(ItemFlag.valueOf(f.toUpperCase()));
                } catch (IllegalArgumentException ignored) {
                }
            }
            meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, e.id);
        });
        return it;
    }
}
