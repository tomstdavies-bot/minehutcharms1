package dev.charms;

import java.util.List;

public final class Weapon {
    public final String id, name, flavor;
    public final int color;
    public final List<String> passives;
    public final Ability ability;
    /** Shown on the action bar when the ability returns false. */
    public final String failMsg;

    public Weapon(String id, String name, int color, String flavor, List<String> passives, Ability ability, String failMsg) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.flavor = flavor;
        this.passives = passives;
        this.ability = ability;
        this.failMsg = failMsg;
    }
}
