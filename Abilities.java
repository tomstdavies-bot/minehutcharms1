package dev.charms;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.StringJoiner;

/** Reusable ability building blocks. Damage values are in HEARTS and ignore armor ("true damage"). */
public final class Abilities {
    private Abilities() {}

    public record Eff(PotionEffectType type, int secs, int amp) {}

    public static Eff eff(PotionEffectType t, int secs, int amp) { return new Eff(t, secs, amp); }

    // ---------------------------------------------------------------- helpers

    public static String pretty(String key) {
        StringBuilder sb = new StringBuilder();
        for (String w : key.split("_")) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return sb.toString();
    }

    public static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(n);
        };
    }

    static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((int) d) : String.valueOf(d);
    }

    static String effText(Eff[] effs) {
        StringJoiner j = new StringJoiner(", ");
        for (Eff e : effs) {
            j.add(pretty(e.type().getKey().getKey()) + " " + roman(e.amp() + 1) + " (" + e.secs() + "s)");
        }
        return j.toString();
    }

    static boolean has(Eff[] a, PotionEffectType t) {
        for (Eff e : a) if (e.type().equals(t)) return true;
        return false;
    }

    static void apply(LivingEntity e, Eff... effs) {
        for (Eff x : effs) {
            e.addPotionEffect(new PotionEffect(x.type(), x.secs() * 20, x.amp(), false, true, true));
        }
    }

    static void snd(Entity e, Sound s, float pitch) {
        e.getWorld().playSound(e.getLocation(), s, 1f, pitch);
    }

    static void ring(Location c, double r, Particle part) {
        World w = c.getWorld();
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20.0;
            w.spawnParticle(part, c.getX() + Math.cos(a) * r, c.getY() + 0.2, c.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
            w.spawnParticle(part, c.getX() + Math.cos(a) * r * 0.5, c.getY() + 0.2, c.getZ() + Math.sin(a) * r * 0.5, 1, 0, 0, 0, 0);
        }
    }

    static void tag(Entity e, CharmsPlugin pl) {
        e.getPersistentDataContainer().set(pl.keyTag, PersistentDataType.BYTE, (byte) 1);
    }

    /** Players in radius that are not you, not allies and in survival/adventure. */
    static List<Player> enemies(Player p, CharmsPlugin pl, double r) {
        List<Player> out = new ArrayList<>();
        for (Player t : p.getWorld().getPlayers()) {
            if (t.equals(p) || t.isDead()) continue;
            if (t.getGameMode() != GameMode.SURVIVAL && t.getGameMode() != GameMode.ADVENTURE) continue;
            if (pl.isAlly(p, t)) continue;
            if (t.getLocation().distanceSquared(p.getLocation()) <= r * r) out.add(t);
        }
        return out;
    }

    /** You plus allies within radius. */
    static List<Player> group(Player p, CharmsPlugin pl, double r) {
        List<Player> out = new ArrayList<>();
        out.add(p);
        for (Player t : p.getWorld().getPlayers()) {
            if (t.equals(p) || t.isDead()) continue;
            if (pl.isAlly(p, t) && t.getLocation().distanceSquared(p.getLocation()) <= r * r) out.add(t);
        }
        return out;
    }

    static double maxHealth(LivingEntity e) {
        var a = e.getAttribute(Attribute.MAX_HEALTH);
        return a == null ? 20.0 : a.getValue();
    }

    // ---------------------------------------------------------------- movement

    public static Ability dash(String name, int cd, double power) {
        return new Ability(name, "Dash forward", cd, (p, pl) -> {
            Vector d = p.getLocation().getDirection();
            d.setY(Math.max(-0.1, Math.min(0.25, d.getY())));
            d.normalize().multiply(power);
            d.setY(d.getY() + 0.15);
            p.setVelocity(d);
            p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation().add(0, 0.5, 0), 14, 0.3, 0.3, 0.3, 0.02);
            snd(p, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.8f);
            return true;
        });
    }

    public static Ability leap(String name, int cd, double up) {
        return new Ability(name, "Leap high into the air", cd, (p, pl) -> {
            Vector v = p.getLocation().getDirection().multiply(0.4);
            v.setY(up);
            p.setVelocity(v);
            p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation(), 18, 0.3, 0.1, 0.3, 0.05);
            snd(p, Sound.ENTITY_ENDER_DRAGON_FLAP, 1.2f);
            return true;
        });
    }

    public static Ability blink(String name, int cd, int dist) {
        return new Ability(name, "Teleport up to " + dist + " blocks forward", cd, (p, pl) -> {
            Location eye = p.getEyeLocation();
            Vector dir = eye.getDirection();
            RayTraceResult r = p.getWorld().rayTraceBlocks(eye, dir, dist, FluidCollisionMode.NEVER, true);
            double d = r == null ? dist : Math.max(0, r.getHitPosition().distance(eye.toVector()) - 0.9);
            Location from = p.getLocation();
            Location to = null;
            for (double t = d; t >= 0.5; t -= 0.5) {
                Location c = from.clone().add(dir.clone().multiply(t));
                if (!c.getBlock().getType().isSolid() && !c.clone().add(0, 1, 0).getBlock().getType().isSolid()) {
                    to = c;
                    break;
                }
            }
            if (to == null) return false;
            p.getWorld().spawnParticle(Particle.PORTAL, from.clone().add(0, 1, 0), 30, 0.3, 0.6, 0.3, 0.3);
            p.teleport(to);
            p.getWorld().spawnParticle(Particle.PORTAL, to.clone().add(0, 1, 0), 30, 0.3, 0.6, 0.3, 0.3);
            snd(p, Sound.ENTITY_ENDERMAN_TELEPORT, 1f);
            return true;
        });
    }

    // ---------------------------------------------------------------- self buffs

    public static Ability buff(String name, int cd, Eff... effs) {
        return new Ability(name, effText(effs), cd, (p, pl) -> {
            apply(p, effs);
            p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 24, 0.4, 0.7, 0.4, 0.02);
            snd(p, Sound.BLOCK_BEACON_POWER_SELECT, 1.3f);
            return true;
        });
    }

    public static Ability heal(String name, int cd, double hearts, Eff... effs) {
        String d = "Restore " + fmt(hearts) + " hearts" + (effs.length > 0 ? ", " + effText(effs) : "");
        return new Ability(name, d, cd, (p, pl) -> {
            p.setHealth(Math.min(maxHealth(p), p.getHealth() + hearts * 2));
            apply(p, effs);
            p.getWorld().spawnParticle(Particle.HEART, p.getLocation().add(0, 1.2, 0), 8, 0.4, 0.5, 0.4, 0);
            snd(p, Sound.ENTITY_PLAYER_LEVELUP, 1.4f);
            return true;
        });
    }

    private static final PotionEffectType[] NEGATIVE = {
            PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.WEAKNESS, PotionEffectType.SLOWNESS,
            PotionEffectType.BLINDNESS, PotionEffectType.HUNGER, PotionEffectType.NAUSEA,
            PotionEffectType.MINING_FATIGUE, PotionEffectType.LEVITATION, PotionEffectType.DARKNESS
    };

    public static Ability cleanse(String name, int cd, Eff... effs) {
        String d = "Remove all negative effects and fire" + (effs.length > 0 ? ", " + effText(effs) : "");
        return new Ability(name, d, cd, (p, pl) -> {
            for (PotionEffectType t : NEGATIVE) p.removePotionEffect(t);
            p.setFireTicks(0);
            apply(p, effs);
            p.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, p.getLocation().add(0, 1, 0), 20, 0.4, 0.7, 0.4, 0);
            snd(p, Sound.ENTITY_ZOMBIE_VILLAGER_CURE, 1.3f);
            return true;
        });
    }

    public static Ability groupHeal(String name, int cd, double radius, double hearts, Eff... effs) {
        String d = "Heal you and allies within " + fmt(radius) + " blocks for " + fmt(hearts) + " hearts"
                + (effs.length > 0 ? ", " + effText(effs) : "");
        return new Ability(name, d, cd, (p, pl) -> {
            for (Player t : group(p, pl, radius)) {
                t.setHealth(Math.min(maxHealth(t), t.getHealth() + hearts * 2));
                apply(t, effs);
                t.getWorld().spawnParticle(Particle.HEART, t.getLocation().add(0, 1.2, 0), 8, 0.4, 0.5, 0.4, 0);
            }
            ring(p.getLocation(), radius, Particle.HAPPY_VILLAGER);
            snd(p, Sound.ENTITY_PLAYER_LEVELUP, 1.0f);
            return true;
        });
    }

    // ---------------------------------------------------------------- area attacks

    public static Ability blast(String name, int cd, double radius, double dmgHearts, double kb, double lift,
                                int fireSecs, Eff... debuffs) {
        List<String> bits = new ArrayList<>();
        if (dmgHearts > 0) bits.add(fmt(dmgHearts) + " hearts true damage");
        if (kb > 0 || lift > 0) bits.add("knockback");
        if (fireSecs > 0) bits.add("ignite " + fireSecs + "s");
        if (debuffs.length > 0) bits.add(effText(debuffs));
        String d = "Hit enemies within " + fmt(radius) + " blocks" + (bits.isEmpty() ? "" : ": " + String.join(", ", bits));
        Particle part = fireSecs > 0 ? Particle.FLAME
                : has(debuffs, PotionEffectType.SLOWNESS) ? Particle.SNOWFLAKE
                : (has(debuffs, PotionEffectType.POISON) || has(debuffs, PotionEffectType.WITHER)) ? Particle.SMOKE
                : has(debuffs, PotionEffectType.BLINDNESS) ? Particle.SQUID_INK
                : (kb > 0.8 ? Particle.CLOUD : Particle.CRIT);
        return new Ability(name, d, cd, (p, pl) -> {
            ring(p.getLocation(), radius, part);
            for (Player t : enemies(p, pl, radius)) {
                if (dmgHearts > 0) pl.trueDamage(t, p, dmgHearts * 2);
                if (kb > 0 || lift > 0) {
                    Vector v = t.getLocation().toVector().subtract(p.getLocation().toVector());
                    v.setY(0);
                    if (v.lengthSquared() < 0.0001) v = p.getLocation().getDirection().setY(0);
                    if (v.lengthSquared() < 0.0001) v = new Vector(1, 0, 0);
                    v.normalize().multiply(kb);
                    v.setY(lift);
                    t.setVelocity(v);
                }
                if (fireSecs > 0) t.setFireTicks(fireSecs * 20);
                apply(t, debuffs);
            }
            snd(p, fireSecs > 0 ? Sound.ENTITY_BLAZE_SHOOT : Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.8f);
            return true;
        });
    }

    public static Ability pull(String name, int cd, double radius, double strength, Eff... debuffs) {
        String d = "Yank enemies within " + fmt(radius) + " blocks toward you"
                + (debuffs.length > 0 ? ": " + effText(debuffs) : "");
        return new Ability(name, d, cd, (p, pl) -> {
            ring(p.getLocation(), radius, Particle.PORTAL);
            for (Player t : enemies(p, pl, radius)) {
                Vector v = p.getLocation().toVector().subtract(t.getLocation().toVector());
                if (v.lengthSquared() < 0.25) continue;
                v.normalize().multiply(strength);
                v.setY(0.3);
                t.setVelocity(v);
                apply(t, debuffs);
            }
            snd(p, Sound.ENTITY_ENDERMAN_TELEPORT, 0.6f);
            return true;
        });
    }

    public static Ability drain(String name, int cd, double radius, double dmgHearts, double healCapHearts) {
        String d = "Drain enemies within " + fmt(radius) + " blocks for " + fmt(dmgHearts)
                + " hearts each, healing you (up to " + fmt(healCapHearts) + " hearts)";
        return new Ability(name, d, cd, (p, pl) -> {
            List<Player> ts = enemies(p, pl, radius);
            if (ts.isEmpty()) return false;
            double total = 0;
            for (Player t : ts) {
                pl.trueDamage(t, p, dmgHearts * 2);
                total += dmgHearts * 2;
                t.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, t.getLocation().add(0, 1, 0), 8, 0.3, 0.5, 0.3, 0);
            }
            p.setHealth(Math.min(maxHealth(p), p.getHealth() + Math.min(total * 0.6, healCapHearts * 2)));
            p.getWorld().spawnParticle(Particle.HEART, p.getLocation().add(0, 1.2, 0), 6, 0.4, 0.5, 0.4, 0);
            snd(p, Sound.ENTITY_WITCH_DRINK, 0.7f);
            return true;
        });
    }

    public static Ability strike(String name, int cd, double radius, double dmgHearts, boolean all) {
        String d = (all ? "Call lightning on every enemy" : "Call lightning on the nearest enemy")
                + " within " + fmt(radius) + " blocks: " + fmt(dmgHearts) + " hearts true damage";
        return new Ability(name, d, cd, (p, pl) -> {
            List<Player> ts = enemies(p, pl, radius);
            if (ts.isEmpty()) return false;
            if (!all) {
                ts.sort(Comparator.comparingDouble(t -> t.getLocation().distanceSquared(p.getLocation())));
                ts = ts.subList(0, 1);
            }
            for (Player t : ts) {
                t.getWorld().strikeLightningEffect(t.getLocation());
                pl.trueDamage(t, p, dmgHearts * 2);
            }
            return true;
        });
    }

    public static Ability fireball(String name, int cd) {
        return new Ability(name, "Launch an explosive fireball", cd, (p, pl) -> {
            Fireball fb = p.launchProjectile(Fireball.class, p.getEyeLocation().getDirection().multiply(1.2));
            fb.setShooter(p);
            fb.setYield(1.5f);
            fb.setIsIncendiary(false);
            tag(fb, pl);
            snd(p, Sound.ENTITY_BLAZE_SHOOT, 0.9f);
            return true;
        });
    }
}
