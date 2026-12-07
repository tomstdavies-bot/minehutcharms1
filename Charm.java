package dev.charms;

import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Charm {
    public final Rarity rarity;
    public final String id, name, lore;
    public final int color;
    public final Map<PotionEffectType, Integer> passives = new LinkedHashMap<>();
    public final List<String> notes = new ArrayList<>();
    public double bonusHearts;
    public int regenLevel;
    public Ability primary, secondary;

    public Charm(Rarity rarity, String id, String name, int color, String lore) {
        this.rarity = rarity;
        this.id = id;
        this.name = name;
        this.color = color;
        this.lore = lore;
    }

    /** Permanent potion effect while the charm is in the offhand. Amplifier 0 = level I. */
    public Charm pass(PotionEffectType t, int amp) { passives.put(t, amp); return this; }
    /** Extra max health in hearts. */
    public Charm hearts(double h) { bonusHearts = h; return this; }
    /** Custom regeneration (safe replacement for the potion): level 1 = 0.4 HP/s. */
    public Charm regen(int level) { regenLevel = level; return this; }
    public Charm note(String s) { notes.add(s); return this; }
    /** F ability. */
    public Charm f(Ability a) { primary = a; return this; }
    /** Shift + F ability. If absent, Shift + F also fires the F ability. */
    public Charm sf(Ability a) { secondary = a; return this; }
}
