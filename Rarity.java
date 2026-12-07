package dev.charms;

import net.kyori.adventure.text.format.NamedTextColor;

public enum Rarity {
    COMMON("Common", NamedTextColor.GRAY),
    UNCOMMON("Uncommon", NamedTextColor.GREEN),
    RARE("Rare", NamedTextColor.AQUA),
    EPIC("Epic", NamedTextColor.DARK_PURPLE),
    ONE_OF_ONE("1 of 1", NamedTextColor.GOLD);

    public final String label;
    public final NamedTextColor color;

    Rarity(String label, NamedTextColor color) {
        this.label = label;
        this.color = color;
    }
}
