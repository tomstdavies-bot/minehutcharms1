package dev.charms;

import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

import java.util.UUID;

public final class WeaponListener implements Listener {
    private final CharmsPlugin pl;
    private final WeaponManager mgr;

    public WeaponListener(CharmsPlugin pl, WeaponManager mgr) {
        this.pl = pl;
        this.mgr = mgr;
    }

    /** Right click with a weapon in the main hand. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        Weapon w = mgr.weaponOf(p.getInventory().getItemInMainHand());
        if (w == null) return;
        mgr.activate(p, w);
    }

    /** Celestial Staff passive: 15% less damage from everything while held. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAnyDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player v)) return;
        Weapon w = mgr.weaponOf(v.getInventory().getItemInMainHand());
        if (w != null && w.id.equals("celestial_staff")) e.setDamage(e.getDamage() * 0.85);
    }

    /** Melee passives: Demon Sword combo, Shadow Reaper backstab, Lightning Katana strike. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMelee(EntityDamageByEntityEvent e) {
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        if (!(e.getDamager() instanceof Player attacker)) return;
        if (!(e.getEntity() instanceof LivingEntity victim)) return;
        Weapon w = mgr.weaponOf(attacker.getInventory().getItemInMainHand());
        if (w == null) return;

        switch (w.id) {
            case "demon_sword" -> {
                UUID id = attacker.getUniqueId();
                UUID tid = victim.getUniqueId();
                long now = System.currentTimeMillis();
                Object[] c = mgr.combos.get(id);
                if (c == null || !tid.equals(c[0]) || now - (long) c[2] > 3000) c = new Object[]{tid, 0, now};
                int n = (int) c[1] + 1;
                c[1] = n;
                c[2] = now;
                if (n >= 4) {
                    e.setDamage(e.getDamage() * 1.2);
                    c[1] = 0;
                    victim.getWorld().spawnParticle(Particle.CRIMSON_SPORE, victim.getLocation().add(0, 1, 0), 25, 0.4, 0.7, 0.4, 0.05);
                    victim.getWorld().playSound(victim.getLocation(), Sound.ENTITY_WITHER_HURT, 0.8f, 0.7f);
                }
                mgr.combos.put(id, c);
            }
            case "shadow_reaper" -> {
                Vector facing = victim.getLocation().getDirection().setY(0);
                Vector toAttacker = attacker.getLocation().toVector().subtract(victim.getLocation().toVector()).setY(0);
                if (facing.lengthSquared() > 0.001 && toAttacker.lengthSquared() > 0.001) {
                    facing.normalize();
                    toAttacker.normalize();
                    if (facing.dot(toAttacker) < -0.35) {
                        e.setDamage(e.getDamage() * 1.5);
                        victim.getWorld().spawnParticle(Particle.SQUID_INK, victim.getLocation().add(0, 1, 0), 15, 0.3, 0.5, 0.3, 0.05);
                        victim.getWorld().playSound(victim.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1f, 0.6f);
                    }
                }
            }
            case "lightning_katana" -> {
                if (Math.random() < 0.15 && !pl.isAlly(attacker, victim)) {
                    Bukkit.getScheduler().runTask(pl, () -> {
                        if (!victim.isValid() || victim.isDead()) return;
                        victim.getWorld().strikeLightningEffect(victim.getLocation());
                        pl.trueDamage(victim, attacker, 3.0);
                    });
                }
            }
            default -> { }
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) { mgr.clearModifiers(e.getPlayer()); }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        mgr.clearModifiers(e.getPlayer());
        mgr.combos.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        mgr.clearModifiers(e.getEntity());
        mgr.combos.remove(e.getEntity().getUniqueId());
    }
}
