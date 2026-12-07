package dev.charms;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;

import static dev.charms.Abilities.*;

/** Right-click abilities for the custom weapons. Damage is in hearts of true damage (ignores armor). */
public final class WeaponAbilities {
    private WeaponAbilities() {}

    // ---------------------------------------------------------------- shared flight (angel sword, lightning katana)

    private static Ability flight(String name, String desc, int cd, int secs, Particle main, Particle tip, boolean wings, Sound sound) {
        return new Ability(name, desc, cd, (p, pl) -> {
            UUID id = p.getUniqueId();
            if (pl.flightUntil.containsKey(id)) return false;
            pl.flightWas.put(id, p.getAllowFlight());
            pl.flightUntil.put(id, System.currentTimeMillis() + secs * 1000L);
            p.setAllowFlight(true);
            p.setFlying(true);
            p.setVelocity(new Vector(0, 0.5, 0));
            snd(p, sound, 1.2f);
            new BukkitRunnable() {
                int ticks = 0;

                @Override
                public void run() {
                    if (!p.isOnline() || p.isDead() || ticks >= secs * 20 || !pl.flightUntil.containsKey(id)) {
                        SpecialAbilities.endFlight(p, pl);
                        cancel();
                        return;
                    }
                    if (wings) drawWings(p, ticks, main, tip);
                    else p.getWorld().spawnParticle(main, p.getLocation().add(0, 1, 0), 6, 0.5, 0.8, 0.5, 0.05);
                    ticks += 2;
                }
            }.runTaskTimer(pl, 0L, 2L);
            return true;
        });
    }

    private static void drawWings(Player p, int tick, Particle main, Particle tip) {
        Location base = p.getLocation();
        double yaw = Math.toRadians(base.getYaw());
        Vector fwd = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        Vector right = new Vector(-Math.cos(yaw), 0, -Math.sin(yaw));
        double flap = Math.sin(tick * 0.3) * 0.4;
        World w = p.getWorld();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i <= 10; i++) {
                double t = i / 10.0;
                double out = 0.3 + t * 2.3;
                double up = 1.2 + t * (1.1 + flap) - t * t * 0.3;
                Location arm = base.clone().add(right.clone().multiply(side * out)).add(0, up, 0)
                        .subtract(fwd.clone().multiply(0.3 + t * 0.15));
                w.spawnParticle(main, arm, 1, 0, 0, 0, 0);
                if (i >= 2 && i % 2 == 0) {
                    for (int j = 1; j <= 5; j++) {
                        Location f = arm.clone().add(0, -j * 0.26, 0).subtract(fwd.clone().multiply(j * 0.06));
                        w.spawnParticle(j > 3 ? tip : main, f, 1, 0, 0, 0, 0);
                    }
                }
            }
        }
    }

    public static Ability angelFlight() {
        return flight("Angel Wings", "Sprout angel wings and fly for 3s", 15, 3, Particle.END_ROD, Particle.CLOUD, true, Sound.ENTITY_ENDER_DRAGON_FLAP);
    }

    public static Ability katanaFlight() {
        return flight("Storm Flight", "Fly freely for 6s like spectator mode, but you can't pass through blocks", 30, 6,
                Particle.ELECTRIC_SPARK, Particle.ELECTRIC_SPARK, false, Sound.ENTITY_LIGHTNING_BOLT_THUNDER);
    }

    // ---------------------------------------------------------------- demon sword: soul drain

    public static Ability soulDrain(int cd, int secs) {
        return new Ability("Soul Drain", "Look at an enemy within 6 blocks: they lose 2 max hearts and you gain 2 (and heal them) for " + secs + "s",
                cd, (p, pl) -> {
            Location eye = p.getEyeLocation();
            RayTraceResult r = p.getWorld().rayTraceEntities(eye, eye.getDirection(), 6, 0.5,
                    e -> e instanceof Player t && !t.equals(p) && !t.isDead() && !pl.isAlly(p, t));
            if (r == null || !(r.getHitEntity() instanceof Player t)) return false;
            if (t.getGameMode() != GameMode.SURVIVAL && t.getGameMode() != GameMode.ADVENTURE) return false;
            if (pl.isImmune(t)) return false;

            NamespacedKey drainKey = new NamespacedKey(pl, "drain_" + p.getUniqueId());
            NamespacedKey gainKey = new NamespacedKey(pl, "demon_gain");
            AttributeInstance tm = t.getAttribute(Attribute.MAX_HEALTH);
            AttributeInstance pm = p.getAttribute(Attribute.MAX_HEALTH);
            if (tm == null || pm == null) return false;
            removeMod(tm, drainKey);
            removeMod(pm, gainKey);
            tm.addModifier(new AttributeModifier(drainKey, -4.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
            pm.addModifier(new AttributeModifier(gainKey, 4.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
            p.setHealth(Math.min(maxHealth(p), p.getHealth() + 4.0));

            Particle.DustOptions red = new Particle.DustOptions(Color.fromRGB(180, 0, 20), 1.6f);
            Vector line = t.getEyeLocation().toVector().subtract(eye.toVector());
            double len = line.length();
            line.normalize();
            for (double d = 0; d < len; d += 0.4) {
                p.getWorld().spawnParticle(Particle.DUST, eye.clone().add(line.clone().multiply(d)), 1, 0, 0, 0, 0, red);
            }
            t.getWorld().spawnParticle(Particle.SOUL, t.getLocation().add(0, 1, 0), 20, 0.4, 0.7, 0.4, 0.03);
            snd(p, Sound.ENTITY_WITHER_AMBIENT, 0.8f);
            t.sendActionBar(net.kyori.adventure.text.Component.text("Your life force is being drained!", net.kyori.adventure.text.format.NamedTextColor.DARK_RED));

            pl.weapons.trackDrain(p.getUniqueId(), t.getUniqueId(), drainKey);
            Bukkit.getScheduler().runTaskLater(pl, () -> {
                Player pp = Bukkit.getPlayer(p.getUniqueId());
                Player tt = Bukkit.getPlayer(t.getUniqueId());
                if (pp != null) removeMod(pp.getAttribute(Attribute.MAX_HEALTH), gainKey);
                if (tt != null) removeMod(tt.getAttribute(Attribute.MAX_HEALTH), drainKey);
            }, secs * 20L);
            return true;
        });
    }

    static void removeMod(AttributeInstance inst, NamespacedKey key) {
        if (inst == null) return;
        for (AttributeModifier m : new ArrayList<>(inst.getModifiers())) {
            if (key.equals(m.getKey())) inst.removeModifier(m);
        }
    }

    // ---------------------------------------------------------------- shadow reaper: shadow dash

    public static Ability shadowDash(int cd, int dist, int invisSecs) {
        Ability dash = blink("dash", 0, dist);
        Ability veil = SpecialAbilities.trueInvisibility(0, invisSecs);
        return new Ability("Shadow Dash", "Dash up to " + dist + " blocks where you look and turn fully invisible (armor and weapon too) for " + invisSecs + "s",
                cd, (p, pl) -> {
            Location from = p.getLocation().clone();
            if (!dash.action.run(p, pl)) return false;
            veil.action.run(p, pl);
            // shadow trail
            Vector line = p.getLocation().toVector().subtract(from.toVector());
            double len = line.length();
            if (len > 0.1) {
                line.normalize();
                for (double d = 0; d < len; d += 0.5) {
                    p.getWorld().spawnParticle(Particle.SMOKE, from.clone().add(line.clone().multiply(d)).add(0, 1, 0), 3, 0.15, 0.3, 0.15, 0.01);
                    p.getWorld().spawnParticle(Particle.SQUID_INK, from.clone().add(line.clone().multiply(d)).add(0, 1, 0), 1, 0.1, 0.2, 0.1, 0.01);
                }
            }
            return true;
        });
    }

    // ---------------------------------------------------------------- celestial staff: sanctuary

    public static Ability sanctuary(int cd, int immuneSecs, int speedSecs) {
        return new Ability("Celestial Ward", "Immune to all damage for " + immuneSecs + "s, Speed II for " + speedSecs + "s", cd, (p, pl) -> {
            pl.immune(p, immuneSecs);
            apply(p, eff(PotionEffectType.SPEED, speedSecs, 1));
            ring(p.getLocation(), 1.4, Particle.END_ROD);
            p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 40, 0.5, 0.9, 0.5, 0.05);
            snd(p, Sound.BLOCK_BEACON_ACTIVATE, 1.4f);
            return true;
        });
    }

    // ---------------------------------------------------------------- poseidon's trident: riptide dash

    public static boolean inWaterOrRain(Player p) {
        if (p.isInWater()) return true;
        World w = p.getWorld();
        Location l = p.getLocation();
        return w.hasStorm() && l.getY() >= w.getHighestBlockYAt(l);
    }

    public static Ability riptide(int cd, double power) {
        return new Ability("Riptide Dash", "Launch forward like Riptide III - only works in water or rain", cd, (p, pl) -> {
            if (!inWaterOrRain(p)) return false;
            Vector d = p.getLocation().getDirection().normalize().multiply(power);
            p.setVelocity(d);
            p.setFallDistance(0);
            p.getWorld().spawnParticle(Particle.SPLASH, p.getLocation().add(0, 1, 0), 40, 0.5, 0.6, 0.5, 0.2);
            p.getWorld().spawnParticle(Particle.BUBBLE_POP, p.getLocation().add(0, 1, 0), 25, 0.5, 0.6, 0.5, 0.1);
            snd(p, Sound.ITEM_TRIDENT_RIPTIDE_3, 1f);
            return true;
        });
    }

    // ---------------------------------------------------------------- flame basher: blazing charge

    public static Ability blazingCharge(int cd, double hearts) {
        return new Ability("Blazing Charge", "Charge forward through enemies and webs: " + fmt(hearts) + " hearts true damage and set on fire", cd, (p, pl) -> {
            Vector dir = p.getLocation().getDirection();
            dir.setY(Math.max(-0.15, Math.min(0.2, dir.getY()))).normalize();
            Set<UUID> hit = new HashSet<>();
            snd(p, Sound.ENTITY_BLAZE_SHOOT, 0.6f);
            new BukkitRunnable() {
                int t = 0;

                @Override
                public void run() {
                    if (!p.isOnline() || p.isDead() || t >= 10) {
                        cancel();
                        return;
                    }
                    p.setVelocity(dir.clone().multiply(1.5));
                    p.setFallDistance(0);
                    Location l = p.getLocation();
                    for (double k = 0; k <= 3.0; k += 0.75) {
                        Location a = l.clone().add(dir.clone().multiply(k));
                        for (int dy = 0; dy <= 1; dy++) {
                            Block b = a.clone().add(0, dy, 0).getBlock();
                            if (b.getType() == Material.COBWEB) b.setType(Material.AIR);
                        }
                    }
                    p.getWorld().spawnParticle(Particle.FLAME, l.clone().add(0, 1, 0), 14, 0.4, 0.6, 0.4, 0.03);
                    p.getWorld().spawnParticle(Particle.LAVA, l.clone().add(0, 1, 0), 2, 0.3, 0.4, 0.3, 0);
                    for (Entity e : p.getNearbyEntities(1.6, 1.6, 1.6)) {
                        if (!(e instanceof Player v) || hit.contains(v.getUniqueId()) || pl.isAlly(p, v)) continue;
                        if (v.getGameMode() != GameMode.SURVIVAL && v.getGameMode() != GameMode.ADVENTURE) continue;
                        hit.add(v.getUniqueId());
                        pl.trueDamage(v, p, hearts * 2);
                        v.setFireTicks(100);
                        v.setVelocity(dir.clone().multiply(0.7).setY(0.35));
                        v.getWorld().spawnParticle(Particle.EXPLOSION, v.getLocation().add(0, 1, 0), 1);
                    }
                    t++;
                }
            }.runTaskTimer(pl, 0L, 2L);
            return true;
        });
    }

    // ---------------------------------------------------------------- obsidian greatsword: gravity smash

    public static Ability gravitySmash(int cd, double radius, double hearts) {
        return new Ability("Gravity Smash", "Hurl enemies within " + fmt(radius) + " blocks 3 blocks up, then smash them down for " + fmt(hearts) + " hearts",
                cd, (p, pl) -> {
            List<Player> targets = enemies(p, pl, radius);
            ring(p.getLocation(), radius, Particle.PORTAL);
            snd(p, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.4f);
            if (targets.isEmpty()) return true;
            for (Player t : targets) t.setVelocity(new Vector(0, 0.72, 0));
            new BukkitRunnable() {
                int tick = 0;
                boolean slammed = false;
                final List<Player> remaining = new ArrayList<>(targets);

                @Override
                public void run() {
                    tick++;
                    if (tick == 9) {
                        for (Player t : remaining) if (t.isOnline() && !t.isDead()) t.setVelocity(new Vector(0, -1.6, 0));
                        slammed = true;
                    }
                    if (slammed && tick >= 11) {
                        Iterator<Player> it = remaining.iterator();
                        while (it.hasNext()) {
                            Player t = it.next();
                            if (!t.isOnline() || t.isDead()) { it.remove(); continue; }
                            if (t.isOnGround()) {
                                pl.trueDamage(t, p, hearts * 2);
                                t.getWorld().spawnParticle(Particle.BLOCK, t.getLocation().add(0, 0.2, 0), 40, 0.6, 0.1, 0.6, 0.1,
                                        Material.OBSIDIAN.createBlockData());
                                t.getWorld().spawnParticle(Particle.EXPLOSION, t.getLocation(), 1);
                                snd(t, Sound.BLOCK_ANVIL_LAND, 0.7f);
                                it.remove();
                            }
                        }
                    }
                    if (remaining.isEmpty() || tick >= 40) cancel();
                }
            }.runTaskTimer(pl, 1L, 1L);
            return true;
        });
    }
}
