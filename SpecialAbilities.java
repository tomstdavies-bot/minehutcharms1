package dev.charms;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.entity.WitherSkull;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.*;

import static dev.charms.Abilities.*;

/** Abilities used by the six 1-of-1 charms. */
public final class SpecialAbilities {
    private SpecialAbilities() {}

    // ------------------------------------------------------------ CLOCK CHARM

    public static Ability timeStop(int cd, double radius, int secs) {
        return new Ability("Time Stop", "Freeze enemies within " + fmt(radius) + " blocks in time for " + secs + "s", cd, (p, pl) -> {
            long until = System.currentTimeMillis() + secs * 1000L;
            for (Player t : enemies(p, pl, radius)) {
                pl.frozen.put(t.getUniqueId(), until);
                t.setVelocity(new Vector(0, 0, 0));
                t.showTitle(Title.title(
                        Component.text("TIME STOPPED", NamedTextColor.GOLD),
                        Component.text("You cannot move or act", NamedTextColor.GRAY),
                        Title.Times.times(Duration.ofMillis(100), Duration.ofSeconds(Math.max(1, secs - 1)), Duration.ofMillis(400))));
            }
            ring(p.getLocation(), radius, Particle.END_ROD);
            snd(p, Sound.BLOCK_BEACON_DEACTIVATE, 0.6f);
            return true;
        });
    }

    public static Ability rewind(int cd) {
        return new Ability("Rewind", "Snap back to where you were 5s ago and recover health you had then", cd, (p, pl) -> {
            Deque<CharmsPlugin.Snap> d = pl.history.get(p.getUniqueId());
            if (d == null || d.isEmpty()) return false;
            CharmsPlugin.Snap s = d.peekFirst();
            if (s.loc().getWorld() == null || !s.loc().getWorld().equals(p.getWorld())) return false;
            p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 30, 0.4, 0.8, 0.4, 0.05);
            p.teleport(s.loc());
            p.setHealth(Math.min(maxHealth(p), Math.max(p.getHealth(), s.health())));
            p.setFireTicks(0);
            p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 30, 0.4, 0.8, 0.4, 0.05);
            snd(p, Sound.BLOCK_BEACON_ACTIVATE, 1.6f);
            return true;
        });
    }

    // ------------------------------------------------------------ FIRE BIRD

    public static Ability fireWings(int cd, int secs) {
        return new Ability("Fire Wings", "Sprout wings of fire and fly for " + secs + "s", cd, (p, pl) -> {
            UUID id = p.getUniqueId();
            if (pl.flightUntil.containsKey(id)) return false;
            pl.flightWas.put(id, p.getAllowFlight());
            pl.flightUntil.put(id, System.currentTimeMillis() + secs * 1000L);
            p.setAllowFlight(true);
            p.setFlying(true);
            p.setVelocity(new Vector(0, 0.6, 0));
            snd(p, Sound.ENTITY_BLAZE_SHOOT, 0.7f);
            new BukkitRunnable() {
                int ticks = 0;

                @Override
                public void run() {
                    if (!p.isOnline() || p.isDead() || ticks >= secs * 20 || !pl.flightUntil.containsKey(id)) {
                        endFlight(p, pl);
                        cancel();
                        return;
                    }
                    wings(p, ticks);
                    ticks += 2;
                }
            }.runTaskTimer(pl, 0L, 2L);
            return true;
        });
    }

    static void endFlight(Player p, CharmsPlugin pl) {
        UUID id = p.getUniqueId();
        if (pl.flightUntil.remove(id) == null) return;
        boolean was = pl.flightWas.getOrDefault(id, false);
        pl.flightWas.remove(id);
        if (p.isOnline()) {
            p.setFlying(false);
            p.setAllowFlight(was);
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 80, 0, false, true, true));
        }
    }

    private static void wings(Player p, int tick) {
        Location base = p.getLocation();
        double yaw = Math.toRadians(base.getYaw());
        Vector fwd = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        Vector right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
        double flap = Math.sin(tick * 0.35) * 0.45;
        World w = p.getWorld();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i <= 9; i++) {
                double t = i / 9.0;
                Location arm = wingPoint(base, right, fwd, side, 0.25 + t * 2.0, 1.15 + t * (0.9 + flap), 0.35 + t * 0.2);
                w.spawnParticle(Particle.FLAME, arm, 1, 0, 0, 0, 0);
                if (i == 3 || i == 5 || i == 7 || i == 9) {
                    for (int j = 1; j <= 5; j++) {
                        Location f = arm.clone().add(0, -j * 0.28, 0).subtract(fwd.clone().multiply(j * 0.1));
                        w.spawnParticle(j > 3 ? Particle.SMALL_FLAME : Particle.FLAME, f, 1, 0, 0, 0, 0);
                    }
                }
            }
        }
        w.spawnParticle(Particle.LAVA, base.clone().add(0, 1, 0), 1, 0.3, 0.3, 0.3, 0);
    }

    private static Location wingPoint(Location base, Vector right, Vector fwd, int side, double out, double up, double back) {
        return base.clone()
                .add(right.clone().multiply(side * out))
                .add(0, up, 0)
                .subtract(fwd.clone().multiply(back));
    }

    // ------------------------------------------------------------ DEMON

    public static Ability demonForm(int cd, int secs) {
        return new Ability("Demon Form", "For " + secs + "s: immune to all damage, Strength II, Speed III", cd, (p, pl) -> {
            pl.immune(p, secs);
            apply(p, eff(PotionEffectType.STRENGTH, secs, 1), eff(PotionEffectType.SPEED, secs, 2));
            snd(p, Sound.ENTITY_RAVAGER_ROAR, 0.7f);
            new BukkitRunnable() {
                int t = 0;

                @Override
                public void run() {
                    if (!p.isOnline() || p.isDead() || t >= secs * 20) {
                        cancel();
                        return;
                    }
                    Location l = p.getLocation();
                    p.getWorld().spawnParticle(Particle.DUST, l.clone().add(0, 1, 0), 8, 0.4, 0.8, 0.4, 0,
                            new Particle.DustOptions(Color.fromRGB(160, 0, 0), 1.5f));
                    p.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, l.clone().add(0, 0.2, 0), 2, 0.3, 0.1, 0.3, 0.01);
                    t += 4;
                }
            }.runTaskTimer(pl, 0L, 4L);
            return true;
        });
    }

    // ------------------------------------------------------------ ANGEL

    public static Ability divineIntervention(int cd, double radius, int invSecs) {
        return new Ability("Divine Intervention",
                "Fully heal yourself and allies within " + fmt(radius) + " blocks and make them invincible for " + invSecs + "s",
                cd, (p, pl) -> {
            for (Player t : group(p, pl, radius)) {
                t.setHealth(maxHealth(t));
                t.setFireTicks(0);
                pl.immune(t, invSecs);
                t.getWorld().spawnParticle(Particle.END_ROD, t.getLocation().add(0, 1, 0), 30, 0.4, 0.9, 0.4, 0.03);
                t.getWorld().spawnParticle(Particle.HEART, t.getLocation().add(0, 1.3, 0), 6, 0.4, 0.5, 0.4, 0);
            }
            ring(p.getLocation(), radius, Particle.END_ROD);
            snd(p, Sound.BLOCK_BEACON_ACTIVATE, 1.5f);
            return true;
        });
    }

    // ------------------------------------------------------------ WITHER

    public static Ability witherBarrage(int cd) {
        return new Ability("Wither Barrage", "Fire 3 wither skulls at once, 1.4 hearts true damage each", cd, (p, pl) -> {
            Vector dir = p.getEyeLocation().getDirection();
            for (int ang : new int[]{-10, 0, 10}) {
                Vector d = dir.clone().rotateAroundY(Math.toRadians(ang)).multiply(1.5);
                WitherSkull s = p.launchProjectile(WitherSkull.class, d);
                s.setShooter(p);
                s.setCharged(false);
                s.setYield(0f);
                s.setIsIncendiary(false);
                tag(s, pl);
            }
            snd(p, Sound.ENTITY_WITHER_SHOOT, 1f);
            return true;
        });
    }

    // ------------------------------------------------------------ INVIS

    public static Ability trueInvisibility(int cd, int secs) {
        return new Ability("True Invisibility", "For " + secs + "s your armor and held items vanish too - nothing of you is visible", cd, (p, pl) -> {
            UUID id = p.getUniqueId();
            pl.trueInvis.put(id, System.currentTimeMillis() + secs * 1000L);
            p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, secs * 20 + 20, 0, true, false, true));
            p.getWorld().spawnParticle(Particle.SMOKE, p.getLocation().add(0, 1, 0), 40, 0.4, 0.8, 0.4, 0.02);
            snd(p, Sound.ENTITY_ENDERMAN_TELEPORT, 1.5f);
            new BukkitRunnable() {
                @Override
                public void run() {
                    Long u = pl.trueInvis.get(id);
                    boolean active = p.isOnline() && !p.isDead() && u != null && u > System.currentTimeMillis();
                    if (active) {
                        hideGear(p);
                    } else {
                        pl.trueInvis.remove(id);
                        if (p.isOnline()) revealGear(p);
                        cancel();
                    }
                }
            }.runTaskTimer(pl, 0L, 5L);
            return true;
        });
    }

    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.HAND, EquipmentSlot.OFF_HAND
    };

    private static void hideGear(Player p) {
        Map<EquipmentSlot, ItemStack> air = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot s : SLOTS) air.put(s, new ItemStack(Material.AIR));
        for (Player v : Bukkit.getOnlinePlayers()) if (!v.equals(p)) v.sendEquipmentChange(p, air);
    }

    private static void revealGear(Player p) {
        Map<EquipmentSlot, ItemStack> real = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot s : SLOTS) {
            ItemStack it = p.getInventory().getItem(s);
            real.put(s, it == null ? new ItemStack(Material.AIR) : it);
        }
        for (Player v : Bukkit.getOnlinePlayers()) if (!v.equals(p)) v.sendEquipmentChange(p, real);
    }
}
