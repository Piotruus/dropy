package pl.dropplugin;

import org.bukkit.Material;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Definicja przedmiotu eventowego wczytana z items.yml. */
public class EventItem {

    public record EffectSpec(PotionEffectType type, int ticks, int amplifier) {}

    public final String id;
    public Material material = Material.STONE;
    public String name = "&f???";
    public List<String> lore = new ArrayList<>();
    public Integer customModelData;
    public boolean glow;
    public boolean unbreakable;
    public Map<String, Integer> enchantments = new LinkedHashMap<>();
    public List<String> flags = new ArrayList<>();

    // zdolność: ON_HIT_EFFECT = efekty dla trafionego przeciwnika (z cooldownem)
    public String abilityType = "NONE";
    public int cooldown = 0;
    public List<EffectSpec> effects = new ArrayList<>();
    public String attackerMessage = "";
    public String victimMessage = "";

    public EventItem(String id) {
        this.id = id;
    }
}
