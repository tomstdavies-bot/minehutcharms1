package dev.charms;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class CharmsPlugin extends JavaPlugin {

    public record Snap(Location loc, double health) {}

    public NamespacedKey keyId, keyTag, healthKey;
    public CharmRegistry registry;
    public WeaponManager weapons;

    public final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();
    public final Map<UUID, Long> immune = new HashMap<>();
    public final Map<UUID, Long> frozen = new HashMap<>();
    public final Map<UUID, Long> flightUntil = new HashMap<>();
    public final Map<UUID, Boolean> flightWas = new HashMap<>();
    public final Map<UUID, Long> trueInvis = new HashMap<>();
    public final Map<UUID, Deque<Snap>> history = new HashMap<>();
    public final Map<UUID, Set<UUID>> allies = new HashMap<>();
    private final Set<UUID> nvApplied = new HashSet<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        keyId = new NamespacedKey(this, "charm_id");
        keyTag = new NamespacedKey(this, "charm_proj");
        healthKey = new NamespacedKey(this, "charm_health");
        registry = new CharmRegistry();
        weapons = new WeaponManager(this);
        weapons.start();
        loadAllies();

        getServer().getPluginManager().registerEvents(new CharmListener(this), this);
        CharmCommand cmd = new CharmCommand(this);
        WeaponCommand wcmd = new WeaponCommand(this);
        if (getCommand("weapon") != null) {
            getCommand("weapon").setExecutor(wcmd);
            getCommand("weapon").setTabCompleter(wcmd);
        }
        for (String name : new String[]{"charm", "ally"}) {
            if (getCommand(name) != null) {
                getCommand(name).setExecutor(cmd);
                getCommand(name).setTabCompleter(cmd);
            }
        }

        new BukkitRunnable() {
            @Override public void run() { tickPassives(); }
        }.runTaskTimer(this, 10L, 10L);
        new BukkitRunnable() {
            @Override public void run() { snapshot(); }
        }.runTaskTimer(this, 20L, 20L);

        getLogger().info("Loaded " + registry.all().size() + " charms.");
    }

    @Override
    public void onDisable() {
        if (weapons != null) weapons.shutdown();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (flightUntil.containsKey(p.getUniqueId())) SpecialAbilities.endFlight(p, this);
            AttributeInstance mh = p.getAttribute(Attribute.MAX_HEALTH);
            if (mh != null) for (AttributeModifier m : new ArrayList<>(mh.getModifiers())) {
                if (healthKey.equals(m.getKey())) mh.removeModifier(m);
            }
        }
    }

    // ------------------------------------------------------------------ items

    public Charm charmOf(ItemStack it) {
        if (it == null || it.getType() != Material.AMETHYST_SHARD || !it.hasItemMeta()) return null;
        String id = it.getItemMeta().getPersistentDataContainer().get(keyId, PersistentDataType.STRING);
        return registry.get(id);
    }

    private static Component line(String s, TextColor c) {
        return Component.text(s, c).decoration(TextDecoration.ITALIC, false);
    }

    public ItemStack create(Charm c) {
        ItemStack it = new ItemStack(Material.AMETHYST_SHARD);
        ItemMeta m = it.getItemMeta();
        m.displayName(Component.text(c.name, TextColor.color(c.color))
                .decoration(TextDecoration.BOLD, true).decoration(TextDecoration.ITALIC, false));
        m.setItemModel(new NamespacedKey("charms", c.id));
        m.setMaxStackSize(1);
        m.getPersistentDataContainer().set(keyId, PersistentDataType.STRING, c.id);

        List<Component> lore = new ArrayList<>();
        lore.add(line(c.rarity.label + " Charm", c.rarity.color));
        lore.add(line("Hold in your offhand to equip", NamedTextColor.DARK_GRAY));
        lore.add(Component.empty());

        for (Map.Entry<PotionEffectType, Integer> e : c.passives.entrySet()) {
            lore.add(line("Passive: " + Abilities.pretty(e.getKey().getKey().getKey()) + " " + Abilities.roman(e.getValue() + 1), NamedTextColor.GREEN));
        }
        if (c.bonusHearts > 0) lore.add(line("Passive: +" + Abilities.fmt(c.bonusHearts) + " max hearts", NamedTextColor.GREEN));
        if (c.regenLevel > 0) lore.add(line("Passive: Regeneration " + Abilities.roman(c.regenLevel), NamedTextColor.GREEN));
        for (String n : c.notes) lore.add(line("Passive: " + n, NamedTextColor.GREEN));

        if (c.secondary == null && c.primary != null) {
            addAbility(lore, "F / Shift+F", c.primary);
        } else {
            if (c.primary != null) addAbility(lore, "F", c.primary);
            if (c.secondary != null) addAbility(lore, "Shift+F", c.secondary);
        }

        lore.add(Component.empty());
        lore.add(Component.text("\u201c" + c.lore + "\u201d", NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, true));
        m.lore(lore);
        it.setItemMeta(m);
        return it;
    }

    private void addAbility(List<Component> lore, String key, Ability a) {
        lore.add(line(key + " \u2014 " + a.name + " (" + a.cooldown + "s)", NamedTextColor.YELLOW));
        lore.add(line("  " + a.desc, NamedTextColor.GRAY));
    }

    // ------------------------------------------------------------------ abilities

    public void activate(Player p, Charm c, boolean sneak) {
        if (isFrozen(p)) return;
        boolean second = sneak && c.secondary != null;
        Ability a = second ? c.secondary : c.primary;
        if (a == null) return;
        String key = c.id + ":" + (second ? 1 : 0);
        long now = System.currentTimeMillis();
        Map<String, Long> m = cooldowns.computeIfAbsent(p.getUniqueId(), k -> new HashMap<>());
        long ready = m.getOrDefault(key, 0L);
        if (now < ready) {
            long left = (ready - now + 999) / 1000;
            p.sendActionBar(Component.text(a.name + " is on cooldown: " + left + "s", NamedTextColor.RED));
            return;
        }
        if (!a.action.run(p, this)) {
            p.sendActionBar(Component.text(a.name + " could not be used (no target or blocked)", NamedTextColor.GRAY));
            return;
        }
        m.put(key, now + a.cooldown * 1000L);
        p.sendActionBar(Component.text(a.name + "!", TextColor.color(c.color)));
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (p.isOnline() && charmOf(p.getInventory().getItemInOffHand()) == c) {
                p.sendActionBar(Component.text("\u2714 " + a.name + " ready", NamedTextColor.GREEN));
            }
        }, a.cooldown * 20L);
    }

    // ------------------------------------------------------------------ state helpers

    public boolean isImmune(Player p) {
        Long u = immune.get(p.getUniqueId());
        if (u == null) return false;
        if (u < System.currentTimeMillis()) { immune.remove(p.getUniqueId()); return false; }
        return true;
    }

    public void immune(Player p, int secs) {
        immune.put(p.getUniqueId(), System.currentTimeMillis() + secs * 1000L);
    }

    public boolean isFrozen(Player p) {
        Long u = frozen.get(p.getUniqueId());
        if (u == null) return false;
        if (u < System.currentTimeMillis()) { frozen.remove(p.getUniqueId()); return false; }
        return true;
    }

    /** Allies = yourself, anyone you added with /ally add, or someone on your scoreboard team. */
    public boolean isAlly(Player a, Entity b) {
        if (!(b instanceof Player pb)) return false;
        if (a.equals(pb)) return true;
        Set<UUID> s = allies.get(a.getUniqueId());
        if (s != null && s.contains(pb.getUniqueId())) return true;
        var ta = a.getScoreboard().getEntryTeam(a.getName());
        var tb = pb.getScoreboard().getEntryTeam(pb.getName());
        return ta != null && ta.equals(tb);
    }

    /** Damage that ignores armor/resistance (but not invincibility). Amount is in HP (2 HP = 1 heart). */
    public void trueDamage(LivingEntity v, Player src, double hp) {
        if (v.isDead() || !v.isValid()) return;
        if (v instanceof Player vp) {
            if (isImmune(vp) || vp.getGameMode() == GameMode.CREATIVE || vp.getGameMode() == GameMode.SPECTATOR) return;
        }
        double abs = v.getAbsorptionAmount();
        if (v.getHealth() + abs - hp <= 0) {
            v.damage(100000, src);
            return;
        }
        if (abs > 0) {
            double take = Math.min(abs, hp);
            v.setAbsorptionAmount(abs - take);
            hp -= take;
        }
        if (hp > 0) v.setHealth(Math.max(0.1, v.getHealth() - hp));
        v.playHurtAnimation(0f);
        v.getWorld().playSound(v.getLocation(), Sound.ENTITY_PLAYER_HURT, 1f, 1f);
    }

    // ------------------------------------------------------------------ tick tasks

    private void tickPassives() {
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            Charm c = charmOf(p.getInventory().getItemInOffHand());
            AttributeInstance mh = p.getAttribute(Attribute.MAX_HEALTH);

            if (mh != null) {
                AttributeModifier cur = null;
                for (AttributeModifier m : mh.getModifiers()) if (healthKey.equals(m.getKey())) cur = m;
                double want = c == null ? 0 : c.bonusHearts * 2;
                if (want <= 0) {
                    if (cur != null) mh.removeModifier(cur);
                } else if (cur == null || cur.getAmount() != want) {
                    if (cur != null) mh.removeModifier(cur);
                    mh.addModifier(new AttributeModifier(healthKey, want, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
                }
            }

            if (c == null) {
                if (nvApplied.remove(id)) p.removePotionEffect(PotionEffectType.NIGHT_VISION);
            } else {
                boolean nv = false;
                for (Map.Entry<PotionEffectType, Integer> e : c.passives.entrySet()) {
                    boolean isNv = e.getKey().equals(PotionEffectType.NIGHT_VISION);
                    // short durations + constant refresh: the effect disappears ~1s after the charm leaves the offhand
                    p.addPotionEffect(new PotionEffect(e.getKey(), isNv ? 260 : 25, e.getValue(), true, false, true));
                    if (isNv) nv = true;
                }
                if (nv) nvApplied.add(id); else if (nvApplied.remove(id)) p.removePotionEffect(PotionEffectType.NIGHT_VISION);
                if (c.regenLevel > 0 && !p.isDead() && mh != null && p.getHealth() < mh.getValue()) {
                    p.setHealth(Math.min(mh.getValue(), p.getHealth() + 0.2 * Math.pow(2, c.regenLevel - 1)));
                }
            }

            Long inv = immune.get(id);
            if (inv != null && inv > now) {
                p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 4, 0.4, 0.8, 0.4, 0.01);
            }
        }
        for (Map.Entry<UUID, Long> en : new ArrayList<>(frozen.entrySet())) {
            Player t = Bukkit.getPlayer(en.getKey());
            if (t == null || en.getValue() < now) { frozen.remove(en.getKey()); continue; }
            t.getWorld().spawnParticle(Particle.END_ROD, t.getLocation().add(0, 1, 0), 6, 0.4, 0.6, 0.4, 0.01);
        }
    }

    private void snapshot() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.isDead()) continue;
            Deque<Snap> d = history.computeIfAbsent(p.getUniqueId(), k -> new ArrayDeque<>());
            d.addLast(new Snap(p.getLocation().clone(), p.getHealth()));
            while (d.size() > 6) d.removeFirst();
        }
    }

    // ------------------------------------------------------------------ allies

    private File allyFile() { return new File(getDataFolder(), "allies.yml"); }

    private void loadAllies() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(allyFile());
        for (String k : y.getKeys(false)) {
            Set<UUID> s = new HashSet<>();
            for (String v : y.getStringList(k)) {
                try { s.add(UUID.fromString(v)); } catch (IllegalArgumentException ignored) {}
            }
            try { allies.put(UUID.fromString(k), s); } catch (IllegalArgumentException ignored) {}
        }
    }

    public void saveAllies() {
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<UUID, Set<UUID>> e : allies.entrySet()) {
            List<String> l = new ArrayList<>();
            for (UUID u : e.getValue()) l.add(u.toString());
            y.set(e.getKey().toString(), l);
        }
        try { y.save(allyFile()); } catch (IOException ex) { getLogger().warning("Could not save allies: " + ex.getMessage()); }
    }
}
