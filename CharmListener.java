package dev.charms;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.WitherSkull;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.UUID;

public final class CharmListener implements Listener {
    private final CharmsPlugin pl;

    public CharmListener(CharmsPlugin pl) { this.pl = pl; }

    /** F = ability 1, Shift+F = ability 2. Only when a charm is already in the OFFHAND. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        Charm c = pl.charmOf(p.getInventory().getItemInOffHand());
        if (c == null) return; // no charm equipped: normal F swap (this is also how you equip: hold it, press F)
        e.setCancelled(true);
        pl.activate(p, c, p.isSneaking());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player v && pl.isImmune(v)) {
            e.setCancelled(true);
            return;
        }
        if (!(e instanceof EntityDamageByEntityEvent ee)) return;
        Entity d = ee.getDamager();

        if (d instanceof Player dp && pl.isFrozen(dp)) {
            e.setCancelled(true);
            return;
        }

        // Wither skulls from the Wither Charm: flat 1.4 hearts, ignores armor
        if (d instanceof WitherSkull ws && ws.getPersistentDataContainer().has(pl.keyTag, PersistentDataType.BYTE)) {
            e.setCancelled(true);
            if (ws.getShooter() instanceof Player shooter && e.getEntity() instanceof LivingEntity le && !pl.isAlly(shooter, le)) {
                pl.trueDamage(le, shooter, 2.8);
            }
            return;
        }

        // Wither Charm passive: 15% on melee hit
        if (d instanceof Player attacker && e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                && e.getEntity() instanceof LivingEntity victim) {
            Charm c = pl.charmOf(attacker.getInventory().getItemInOffHand());
            if (c != null && c.id.equals("wither") && Math.random() < 0.15) {
                victim.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 40, 0));
                victim.addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, 40, 0));
            }
        }
    }

    /** Time Stop: frozen players can look around but not move. */
    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        if (!pl.isFrozen(p)) return;
        Location f = e.getFrom(), t = e.getTo();
        if (t == null) return;
        if (f.getX() != t.getX() || f.getY() != t.getY() || f.getZ() != t.getZ()) {
            Location n = f.clone();
            n.setYaw(t.getYaw());
            n.setPitch(t.getPitch());
            e.setTo(n);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (pl.isFrozen(e.getPlayer())) e.setCancelled(true);
    }

    /** Fireballs / wither skulls from charms never break blocks. */
    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        if (e.getEntity().getPersistentDataContainer().has(pl.keyTag, PersistentDataType.BYTE)) e.blockList().clear();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        String url = pl.getConfig().getString("resource-pack.url", "");
        if (url != null && !url.isBlank()) {
            e.getPlayer().setResourcePack(url, pl.getConfig().getString("resource-pack.sha1", ""), false);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        UUID id = p.getUniqueId();
        if (pl.flightUntil.containsKey(id)) SpecialAbilities.endFlight(p, pl);
        pl.frozen.remove(id);
        pl.immune.remove(id);
        pl.trueInvis.remove(id);
        pl.history.remove(id);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        UUID id = e.getEntity().getUniqueId();
        pl.frozen.remove(id);
        pl.immune.remove(id);
        pl.trueInvis.remove(id);
        pl.history.remove(id);
    }
}
