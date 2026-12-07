package dev.charms;

import org.bukkit.entity.Player;

public final class Ability {
    public interface Action {
        /** @return true if the ability was used (cooldown starts), false if it could not be used. */
        boolean run(Player p, CharmsPlugin plugin);
    }

    public final String name, desc;
    public final int cooldown;
    public final Action action;

    public Ability(String name, String desc, int cooldown, Action action) {
        this.name = name;
        this.desc = desc;
        this.cooldown = cooldown;
        this.action = action;
    }
}
