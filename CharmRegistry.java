package dev.charms;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import static dev.charms.Abilities.*;
import static dev.charms.Rarity.*;
import static org.bukkit.potion.PotionEffectType.*;

/**
 * Every charm lives here. Format (the texture script reads it, keep it on one line):
 *   new Charm(RARITY,"id","Display Name",0xRRGGBB,"lore")
 * Damage numbers are hearts (true damage). Durations are seconds. Amplifier 0 = level I.
 */
public final class CharmRegistry {
    private final Map<String, Charm> all = new LinkedHashMap<>();

    public Charm get(String id) { return id == null ? null : all.get(id.toLowerCase()); }
    public Collection<Charm> all() { return all.values(); }
    private void add(Charm c) { all.put(c.id, c); }

    public CharmRegistry() {
        // =============================================== COMMON (8)
        add(new Charm(COMMON,"ember","Ember Charm",0xF58153,"Warm to the touch, even in the dead of winter.")
                .f(blast("Scorch",25,4,0.5,0.3,0.2,3)).sf(dash("Heat Dash",25,1.1)));
        add(new Charm(COMMON,"gale","Gale Charm",0x81DFB9,"It hums whenever the wind changes its mind.")
                .f(dash("Gale Rush",22,1.3)).sf(leap("Updraft",22,0.9)));
        add(new Charm(COMMON,"pebble","Pebble Charm",0xC0B49E,"Small, stubborn, and impossible to lose.")
                .f(buff("Stone Skin",30,eff(RESISTANCE,3,0),eff(ABSORPTION,6,0)))
                .sf(blast("Rockslide",28,3,0.5,0.6,0.3,0)));
        add(new Charm(COMMON,"sprout","Sprout Charm",0x5CB85C,"A seedling that refuses to wilt.")
                .pass(JUMP_BOOST,0)
                .f(heal("Mend",35,3)).sf(cleanse("Purify",35)));
        add(new Charm(COMMON,"frost","Frost Charm",0x95EDF5,"Breathe on it and it fogs with ice.")
                .f(blast("Chill",28,4,0,0.1,0,0,eff(SLOWNESS,3,0)))
                .sf(buff("Ice Step",28,eff(SPEED,4,1))));
        add(new Charm(COMMON,"spark","Spark Charm",0xF0F569,"Static clings to it like a promise.")
                .pass(HASTE,0)
                .f(blast("Static Jolt",26,3,1,0.5,0.3,0)).sf(buff("Overclock",30,eff(SPEED,4,1))));
        add(new Charm(COMMON,"dusk","Dusk Charm",0x7A4FB5,"Carried by those who walk home last.")
                .f(blast("Dim",28,4,0,0,0,0,eff(BLINDNESS,2,0))).sf(blink("Shadow Step",28,5)));
        add(new Charm(COMMON,"tide","Tide Charm",0x26BFBF,"Still smells faintly of the sea.")
                .pass(WATER_BREATHING,0).pass(DOLPHINS_GRACE,0)
                .f(blast("Surge",26,4,0.5,0.9,0.2,0)).sf(dash("Riptide Dash",26,1.3)));

        // =============================================== UNCOMMON (6)
        add(new Charm(UNCOMMON,"cinder","Cinder Charm",0xA13F0A,"Forged from the last ember of a dying fire.")
                .f(blast("Flame Nova",30,5,1,0.5,0.3,5)).sf(dash("Blazing Dash",30,1.5)));
        add(new Charm(UNCOMMON,"zephyr","Zephyr Charm",0xF5F5F5,"Stolen from a storm that never noticed.")
                .pass(JUMP_BOOST,1)
                .f(blink("Blink",28,7)).sf(leap("Skyward",28,1.2)));
        add(new Charm(UNCOMMON,"granite","Granite Charm",0x56667A,"Mountains remember. So does this.")
                .f(buff("Fortify",32,eff(RESISTANCE,4,0),eff(ABSORPTION,6,0)))
                .sf(blast("Tremor",32,4,1.5,0.9,0.4,0,eff(SLOWNESS,2,0))));
        add(new Charm(UNCOMMON,"bloom","Bloom Charm",0xFF7FB5,"It blossoms again after every wound.")
                .f(heal("Rejuvenate",32,4)).sf(cleanse("Renew",32,eff(ABSORPTION,8,0))));
        add(new Charm(UNCOMMON,"glacier","Glacier Charm",0x4DCAF5,"Older than the oldest memory.")
                .f(blast("Frost Nova",32,5,0.5,0.2,0,0,eff(SLOWNESS,3,1)))
                .sf(buff("Ice Armor",32,eff(ABSORPTION,8,1))));
        add(new Charm(UNCOMMON,"volt","Volt Charm",0xF5DA0A,"Hold it too long and your hair stands up.")
                .pass(HASTE,1)
                .f(strike("Chain Bolt",30,8,1.5,false)).sf(buff("Surge",30,eff(SPEED,4,2))));

        // =============================================== RARE (13)
        add(new Charm(RARE,"inferno","Inferno Charm",0xF50A52,"Born in a furnace that never cooled.")
                .pass(HASTE,0)
                .f(blast("Fire Nova",38,6,2,0.7,0.4,6)).sf(fireball("Fireball",35)));
        add(new Charm(RARE,"tempest","Tempest Charm",0x335BF5,"Every thunderclap is a tiny heartbeat.")
                .f(strike("Lightning Strike",36,10,2.5,false)).sf(dash("Gust Dash",36,1.8)));
        add(new Charm(RARE,"void","Void Charm",0x210A7B,"It looks back when you stare long enough.")
                .pass(NIGHT_VISION,0)
                .f(blink("Rift Step",38,9)).sf(pull("Singularity",38,7,1.1)));
        add(new Charm(RARE,"titan","Titan Charm",0xB97F2C,"Carried once by someone far too strong.")
                .hearts(2)
                .f(blast("Seismic Slam",40,5,2.5,1.4,0.5,0))
                .sf(buff("Iron Will",40,eff(RESISTANCE,4,1),eff(ABSORPTION,6,1))));
        add(new Charm(RARE,"venom","Venom Charm",0x7CFC00,"A single drop ended a dynasty.")
                .f(blast("Toxic Cloud",38,5,0.5,0.2,0,0,eff(POISON,4,1)))
                .sf(blast("Debilitate",38,6,0,0,0,0,eff(WEAKNESS,5,0),eff(SLOWNESS,4,0))));
        add(new Charm(RARE,"phantom","Phantom Charm",0x9EAADA,"Half here. Half somewhere else.")
                .pass(JUMP_BOOST,1).pass(SLOW_FALLING,0)
                .f(blink("Phase Blink",36,10)).sf(buff("Spectral Rush",36,eff(SPEED,5,2),eff(ABSORPTION,6,0))));
        add(new Charm(RARE,"vampire","Vampire Charm",0x960A41,"It only ever feels warm after a fight.")
                .f(drain("Blood Drain",38,5,2,3)).sf(buff("Blood Rush",38,eff(STRENGTH,5,1),eff(SPEED,5,1))));
        add(new Charm(RARE,"tectonic","Tectonic Charm",0x7F4A48,"The ground leans in to listen.")
                .hearts(1)
                .f(blast("Quake",40,6,2,1.2,0.6,0,eff(SLOWNESS,3,1)))
                .sf(blast("Fault Line",40,5,1,0.2,1.0,0)));
        add(new Charm(RARE,"aurora","Aurora Charm",0x45F5B1,"Caught between the stars one quiet night.")
                .regen(1)
                .f(groupHeal("Aurora Heal",42,7,5,eff(SPEED,4,1))).sf(cleanse("Cleansing Light",42,eff(SPEED,4,2))));
        add(new Charm(RARE,"sunfire","Sunfire Charm",0xF59A0A,"A sliver of noon, kept in a pocket.")
                .pass(HASTE,1)
                .f(blast("Solar Flare",40,6,1,0.4,0.2,4,eff(BLINDNESS,2,0))).sf(fireball("Sun Dart",36)));
        add(new Charm(RARE,"tidal","Tidal Charm",0x1F6ABA,"The moon pulls at it, and it answers.")
                .pass(WATER_BREATHING,0).pass(DOLPHINS_GRACE,0).hearts(1)
                .f(blast("Tsunami",40,6,1.5,1.6,0.3,0)).sf(pull("Undertow",40,6,0.9,eff(SLOWNESS,2,1))));
        add(new Charm(RARE,"shadow","Shadow Charm",0x4C1D4F,"Your shadow knows its name.")
                .pass(NIGHT_VISION,0)
                .f(blast("Blackout",40,7,0,0,0,0,eff(BLINDNESS,3,0),eff(SLOWNESS,3,0)))
                .sf(buff("Shadow Veil",40,eff(INVISIBILITY,4,0),eff(SPEED,4,2))));
        add(new Charm(RARE,"crystal","Crystal Charm",0xEDA8F4,"Every facet shows a different fight.")
                .hearts(1.5)
                .f(blast("Prism Burst",40,5,2.5,0.6,0.3,0,eff(GLOWING,5,0)))
                .sf(buff("Crystal Shield",40,eff(ABSORPTION,10,2),eff(RESISTANCE,3,0))));

        // =============================================== EPIC (10)
        add(new Charm(EPIC,"magma","Magma Charm",0xF51F0A,"The heart of a mountain that chose to burn.")
                .hearts(3)
                .f(blast("Eruption",50,7,3,0.8,0.9,6)).sf(fireball("Meteor",40)));
        add(new Charm(EPIC,"stormcaller","Stormcaller Charm",0x7F79F5,"The sky answers when it is raised.")
                .pass(HASTE,1)
                .f(strike("Thunderstorm",55,8,2.5,true)).sf(dash("Tempest Dash",45,2.2)));
        add(new Charm(EPIC,"abyss","Abyss Charm",0x0A448A,"Where light ends, this begins.")
                .pass(NIGHT_VISION,0).pass(DOLPHINS_GRACE,0).pass(WATER_BREATHING,0).regen(1)
                .f(pull("Maelstrom",50,8,1.3,eff(SLOWNESS,3,2))).sf(drain("Crushing Depths",50,6,3,4)));
        add(new Charm(EPIC,"colossus","Colossus Charm",0x60460A,"Cut from a giant's last breath of stone.")
                .hearts(4)
                .f(blast("Earthbreaker",55,6,3.5,1.6,0.7,0,eff(SLOWNESS,3,1)))
                .sf(buff("Bulwark",50,eff(RESISTANCE,5,1),eff(ABSORPTION,8,2))));
        add(new Charm(EPIC,"plague","Plague Charm",0x568621,"Whispered about. Never held twice.")
                .f(blast("Pestilence",55,7,1,0.2,0,0,eff(POISON,5,1),eff(WITHER,3,0),eff(WEAKNESS,5,0)))
                .sf(cleanse("Antidote",50,eff(REGENERATION,4,1),eff(ABSORPTION,6,1))));
        add(new Charm(EPIC,"eclipse","Eclipse Charm",0x0C1A29,"The day the sun blinked and forgot to open.")
                .pass(NIGHT_VISION,0).hearts(2)
                .f(blast("Black Out",55,8,0,0,0,0,eff(BLINDNESS,4,0),eff(GLOWING,6,0),eff(SLOWNESS,3,1)))
                .sf(blink("Umbral Leap",45,13)));
        add(new Charm(EPIC,"bloodmoon","Blood Moon Charm",0x760A0A,"Rises only when someone has to fall.")
                .regen(1)
                .f(drain("Crimson Drain",55,6,3,5)).sf(buff("Frenzy",50,eff(STRENGTH,6,1),eff(SPEED,6,2))));
        add(new Charm(EPIC,"radiant","Radiant Charm",0xF5F3AA,"Pure light, pressed into something small.")
                .regen(1).hearts(2)
                .f(groupHeal("Radiance",55,8,8,eff(ABSORPTION,8,1)))
                .sf(blast("Smite",50,6,2.5,0.5,0.3,0,eff(GLOWING,6,0))));
        add(new Charm(EPIC,"tyrant","Tyrant Charm",0x5E0A90,"Crowns are heavy. This is heavier.")
                .hearts(3).pass(RESISTANCE,0)
                .f(blast("Domination",55,8,1,0.3,0,0,eff(WEAKNESS,5,1),eff(SLOWNESS,5,1)))
                .sf(buff("Iron Throne",50,eff(RESISTANCE,5,1),eff(ABSORPTION,8,2))));
        add(new Charm(EPIC,"cosmic","Cosmic Charm",0xC277F5,"A small piece of everything, borrowed.")
                .pass(HASTE,1).pass(JUMP_BOOST,2).pass(SLOW_FALLING,0)
                .f(pull("Gravity Well",55,10,1.5,eff(LEVITATION,1,0))).sf(blink("Warp",45,14)));

        // =============================================== 1 OF 1 (6)
        add(new Charm(ONE_OF_ONE,"clock","Clock Charm",0xF2BF45,"Time is a river. This one owns the dam.")
                .pass(HASTE,1)
                .f(SpecialAbilities.timeStop(60,10,4)).sf(SpecialAbilities.rewind(45)));
        add(new Charm(ONE_OF_ONE,"firebird","Fire Bird Charm",0xF55C1F,"Born in flame. Reborn in every fight.")
                .pass(STRENGTH,1)
                .f(SpecialAbilities.fireWings(45,6)));
        add(new Charm(ONE_OF_ONE,"demon","Demon Charm",0xC8323C,"A bargain struck in a language that burns.")
                .pass(RESISTANCE,0)
                .f(SpecialAbilities.demonForm(60,8)));
        add(new Charm(ONE_OF_ONE,"angel","Angel Charm",0x4A90D9,"Mercy, bottled and given wings.")
                .hearts(4).regen(1)
                .note("14 hearts total")
                .f(SpecialAbilities.divineIntervention(70,8,4)));
        add(new Charm(ONE_OF_ONE,"wither","Wither Charm",0x335438,"What is left when even the dark gives up.")
                .note("15% chance on hit: Wither + Hunger for 2s")
                .f(SpecialAbilities.witherBarrage(40)));
        add(new Charm(ONE_OF_ONE,"invis","Invisibility Charm",0xC7DBD1,"You never saw it. That's the point.")
                .pass(INVISIBILITY,0)
                .f(SpecialAbilities.trueInvisibility(60,10)));
    }
}
