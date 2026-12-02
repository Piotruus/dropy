package pl.dropplugin;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Zdolności przedmiotów eventowych (np. Kosa: oślepienie co minutę). */
public class EventItemListener implements Listener {

    private final DropPlugin plugin;
    /** gracz -> (id przedmiotu -> czas końca cooldownu w ms) */
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();

    public EventItemListener(DropPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player p)) return;
        if (!(e.getEntity() instanceof LivingEntity victim)) return;

        ItemStack hand = p.getInventory().getItemInMainHand();
        String id = plugin.items().idOf(hand);
        if (id == null) return;
        EventItem ei = plugin.items().get(id);
        if (ei == null || !ei.abilityType.equals("ON_HIT_EFFECT")) return;

        long now = System.currentTimeMillis();
        Map<String, Long> map = cooldowns.computeIfAbsent(p.getUniqueId(), k -> new HashMap<>());
        Long until = map.get(ei.id);
        if (until != null && until > now) return;
        map.put(ei.id, now + ei.cooldown * 1000L);

        for (EventItem.EffectSpec ef : ei.effects) {
            victim.addPotionEffect(new PotionEffect(ef.type(), ef.ticks(), ef.amplifier()));
        }

        String targetName = victim.getName();
        if (!ei.attackerMessage.isEmpty()) {
            p.sendActionBar(ItemManager.legacy(ei.attackerMessage.replace("{TARGET}", targetName).replace("{PLAYER}", p.getName())));
        }
        if (victim instanceof Player vp && !ei.victimMessage.isEmpty()) {
            vp.sendActionBar(ItemManager.legacy(ei.victimMessage.replace("{TARGET}", targetName).replace("{PLAYER}", p.getName())));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        cooldowns.remove(e.getPlayer().getUniqueId());
    }
}
