package dev.charms;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class WeaponRegistry {
    private final Map<String, Weapon> all = new LinkedHashMap<>();

    public Weapon get(String id) { return id == null ? null : all.get(id.toLowerCase()); }
    public Collection<Weapon> all() { return all.values(); }
    private void add(Weapon w) { all.put(w.id, w); }

    public WeaponRegistry() {
        add(new Weapon("angel_sword", "Angel Sword", 0xF2F7FF, "Forged from a feather that never fell.",
                List.of("Speed II while held"),
                WeaponAbilities.angelFlight(), "Already flying"));

        add(new Weapon("demon_sword", "Demon Sword", 0xC81E2D, "It remembers every soul it has tasted.",
                List.of("Every 4th consecutive hit deals 20% extra damage (doesn't stack)"),
                WeaponAbilities.soulDrain(50, 20), "Look directly at an enemy within 6 blocks"));

        add(new Weapon("shadow_reaper", "Shadow Reaper", 0x8A64E8, "You only see it once.",
                List.of("+50% damage when hitting from behind"),
                WeaponAbilities.shadowDash(20, 15, 4), "No room to dash that way"));

        add(new Weapon("celestial_staff", "Celestial Staff", 0xFFE08A, "The stars lean in to listen.",
                List.of("Take 15% less damage while held"),
                WeaponAbilities.sanctuary(25, 6, 10), "Could not use ability"));

        add(new Weapon("poseidons_trident", "Poseidon's Trident", 0x38C4E8, "The sea answers to whoever holds it.",
                List.of("Heal 0.3 hearts per second while in water"),
                WeaponAbilities.riptide(6, 2.8), "You need to be in water or rain"));

        add(new Weapon("flame_basher", "Flame Basher", 0xFF7A1C, "Heavy enough to bruise a mountain, hot enough to melt it.",
                List.of("Permanent Fire Resistance while in your inventory"),
                WeaponAbilities.blazingCharge(26, 3), "Could not use ability"));

        add(new Weapon("lightning_katana", "Lightning Katana", 0xFFEB5A, "Drawn faster than thunder can follow.",
                List.of("15% chance on hit to strike lightning for 1.5 hearts"),
                WeaponAbilities.katanaFlight(), "Already flying"));

        add(new Weapon("obsidian_greatsword", "Obsidian Greatsword", 0xB35CF0, "Cooled in the dark between two worlds.",
                List.of("Resistance I while held"),
                WeaponAbilities.gravitySmash(18, 5, 2.5), "Could not use ability"));
    }
}
