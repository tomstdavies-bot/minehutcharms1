package dev.charms;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public final class WeaponManager {
    private final CharmsPlugin pl;
    public final WeaponRegistry registry = new WeaponRegistry();
    public final NamespacedKey keyWeapon;

    /** attacker -> {target, count, lastHitMillis} for the Demon Sword combo. */
    final Map<UUID, Object[]> combos = new HashMap<>();
    /** attacker -> (target, modifier key) for active Soul Drains, so they can be cleaned up. */
    private final Map<UUID, Map<UUID, NamespacedKey>> drains = new HashMap<>();

    public WeaponManager(CharmsPlugin pl) {
        this.pl = pl;
        this.keyWeapon = new NamespacedKey(pl, "weapon_id");
    }

    public void start() {
        Bukkit.getPluginManager().registerEvents(new WeaponListener(pl, this), pl);
        new BukkitRunnable() {
            @Override public void run() { tick(); }
        }.runTaskTimer(pl, 10L, 10L);
    }

    public void shutdown() {
        for (Player p : Bukkit.getOnlinePlayers()) clearModifiers(p);
    }

    // ------------------------------------------------------------------ items

    public Weapon weaponOf(ItemStack it) {
        if (it == null || it.getType() != Material.NETHERITE_SWORD || !it.hasItemMeta()) return null;
        return registry.get(it.getItemMeta().getPersistentDataContainer().get(keyWeapon, PersistentDataType.STRING));
    }

    private static Component line(String s, TextColor c) {
        return Component.text(s, c).decoration(TextDecoration.ITALIC, false);
    }

    public ItemStack create(Weapon w) {
        ItemStack it = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta m = it.getItemMeta();
        m.displayName(Component.text(w.name, TextColor.color(w.color))
                .decoration(TextDecoration.BOLD, true).decoration(TextDecoration.ITALIC, false));
        m.setItemModel(new NamespacedKey("charms", w.id));
        m.addEnchant(Enchantment.SHARPNESS, 5, true);
        m.setUnbreakable(true);
        m.getPersistentDataContainer().set(keyWeapon, PersistentDataType.STRING, w.id);

        List<Component> lore = new ArrayList<>();
        lore.add(line("Legendary Weapon", NamedTextColor.GOLD));
        lore.add(Component.empty());
        for (String ps : w.passives) lore.add(line("Passive: " + ps, NamedTextColor.GREEN));
        lore.add(line("Right Click \u2014 " + w.ability.name + " (" + w.ability.cooldown + "s)", NamedTextColor.YELLOW));
        lore.add(line("  " + w.ability.desc, NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("\u201c" + w.flavor + "\u201d", NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, true));
        m.lore(lore);
        it.setItemMeta(m);
        return it;
    }

    // ------------------------------------------------------------------ right click

    public void activate(Player p, Weapon w) {
        if (pl.isFrozen(p)) return;
        Ability a = w.ability;
        String key = "w:" + w.id;
        long now = System.currentTimeMillis();
        Map<String, Long> m = pl.cooldowns.computeIfAbsent(p.getUniqueId(), k -> new HashMap<>());
        long ready = m.getOrDefault(key, 0L);
        if (now < ready) {
            long left = (ready - now + 999) / 1000;
            p.sendActionBar(Component.text(a.name + " is on cooldown: " + left + "s", NamedTextColor.RED));
            return;
        }
        if (!a.action.run(p, pl)) {
            p.sendActionBar(Component.text(w.failMsg, NamedTextColor.GRAY));
            return;
        }
        m.put(key, now + a.cooldown * 1000L);
        p.sendActionBar(Component.text(a.name + "!", TextColor.color(w.color)));
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (p.isOnline()) p.sendActionBar(Component.text("\u2714 " + a.name + " ready", NamedTextColor.GREEN));
        }, a.cooldown * 20L);
    }

    // ------------------------------------------------------------------ passives that tick

    private void tick() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.isDead()) continue;
            PlayerInventory inv = p.getInventory();
            Weapon held = weaponOf(inv.getItemInMainHand());
            if (held != null) {
                switch (held.id) {
                    case "angel_sword" -> p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 25, 1, true, false, true));
                    case "obsidian_greatsword" -> p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 25, 0, true, false, true));
                    case "poseidons_trident" -> {
                        if (p.isInWater()) {
                            double max = Abilities.maxHealth(p);
                            if (p.getHealth() < max) {
                                p.setHealth(Math.min(max, p.getHealth() + 0.3));
                                p.getWorld().spawnParticle(Particle.HEART, p.getLocation().add(0, 1.8, 0), 1, 0.2, 0.1, 0.2, 0);
                            }
                        }
                    }
                    default -> { }
                }
            }
            // Flame Basher: anywhere in the inventory
            boolean hasBasher = false;
            for (ItemStack s : inv.getContents()) {
                Weapon w = weaponOf(s);
                if (w != null && w.id.equals("flame_basher")) { hasBasher = true; break; }
            }
            if (hasBasher) p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 40, 0, true, false, true));
        }
    }

    // ------------------------------------------------------------------ soul drain bookkeeping

    public void trackDrain(UUID attacker, UUID target, NamespacedKey key) {
        drains.computeIfAbsent(attacker, k -> new HashMap<>()).put(target, key);
    }

    /** Remove every drain/gain attribute modifier from this player (death, quit, join, shutdown). */
    public void clearModifiers(Player p) {
        AttributeInstance mh = p.getAttribute(Attribute.MAX_HEALTH);
        if (mh == null) return;
        for (AttributeModifier m : new ArrayList<>(mh.getModifiers())) {
            NamespacedKey k = m.getKey();
            if (k.getNamespace().equals(pl.getName().toLowerCase()) && (k.getKey().startsWith("drain_") || k.getKey().equals("demon_gain"))) {
                mh.removeModifier(m);
            }
        }
    }
}
