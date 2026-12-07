package dev.charms;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public final class CharmCommand implements CommandExecutor, TabCompleter {
    private final CharmsPlugin pl;

    public CharmCommand(CharmsPlugin pl) { this.pl = pl; }

    private static void msg(CommandSender s, String t, NamedTextColor c) { s.sendMessage(Component.text(t, c)); }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (cmd.getName().equalsIgnoreCase("ally")) return ally(s, a);

        if (!s.hasPermission("charms.admin")) { msg(s, "No permission.", NamedTextColor.RED); return true; }
        if (a.length == 0) { msg(s, "/charm <give <player> <id|all> [--force] | list | reset <id>>", NamedTextColor.YELLOW); return true; }

        switch (a[0].toLowerCase()) {
            case "list" -> {
                for (Rarity r : Rarity.values()) {
                    StringBuilder sb = new StringBuilder();
                    int n = 0;
                    for (Charm c : pl.registry.all()) if (c.rarity == r) { if (n++ > 0) sb.append(", "); sb.append(c.id); }
                    s.sendMessage(Component.text(r.label + " (" + n + "): ", r.color).append(Component.text(sb.toString(), NamedTextColor.WHITE)));
                }
            }
            case "give" -> {
                if (a.length < 3) { msg(s, "/charm give <player> <id|all> [--force]", NamedTextColor.YELLOW); return true; }
                Player t = Bukkit.getPlayerExact(a[1]);
                if (t == null) { msg(s, "Player not online.", NamedTextColor.RED); return true; }
                boolean force = a.length > 3 && a[3].equalsIgnoreCase("--force");
                List<Charm> list = new ArrayList<>();
                if (a[2].equalsIgnoreCase("all")) list.addAll(pl.registry.all());
                else {
                    Charm c = pl.registry.get(a[2]);
                    if (c == null) { msg(s, "Unknown charm. Use /charm list", NamedTextColor.RED); return true; }
                    list.add(c);
                }
                List<String> issued = new ArrayList<>(pl.getConfig().getStringList("issued"));
                for (Charm c : list) {
                    if (c.rarity == Rarity.ONE_OF_ONE) {
                        if (issued.contains(c.id) && !force) {
                            msg(s, c.name + " is a 1 of 1 and was already handed out. Add --force to give another.", NamedTextColor.RED);
                            continue;
                        }
                        if (!issued.contains(c.id)) issued.add(c.id);
                    }
                    ItemStack it = pl.create(c);
                    for (ItemStack left : t.getInventory().addItem(it).values()) t.getWorld().dropItemNaturally(t.getLocation(), left);
                    s.sendMessage(Component.text("Gave " + c.name + " to " + t.getName(), TextColor.color(c.color)));
                }
                pl.getConfig().set("issued", issued);
                pl.saveConfig();
            }
            case "reset" -> {
                if (a.length < 2) { msg(s, "/charm reset <id>", NamedTextColor.YELLOW); return true; }
                List<String> issued = new ArrayList<>(pl.getConfig().getStringList("issued"));
                issued.remove(a[1].toLowerCase());
                pl.getConfig().set("issued", issued);
                pl.saveConfig();
                msg(s, "Reset issued status for " + a[1], NamedTextColor.GREEN);
            }
            default -> msg(s, "Unknown subcommand.", NamedTextColor.RED);
        }
        return true;
    }

    private boolean ally(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) { msg(s, "Players only.", NamedTextColor.RED); return true; }
        Set<UUID> set = pl.allies.computeIfAbsent(p.getUniqueId(), k -> new HashSet<>());
        if (a.length == 0 || a[0].equalsIgnoreCase("list")) {
            StringJoiner j = new StringJoiner(", ");
            for (UUID u : set) { String n = Bukkit.getOfflinePlayer(u).getName(); j.add(n == null ? u.toString() : n); }
            msg(s, "Allies: " + (set.isEmpty() ? "none" : j.toString()), NamedTextColor.YELLOW);
            return true;
        }
        if (a.length < 2) { msg(s, "/ally <add|remove|list> [player]", NamedTextColor.YELLOW); return true; }
        if (a[0].equalsIgnoreCase("add")) {
            Player t = Bukkit.getPlayerExact(a[1]);
            if (t == null || t.equals(p)) { msg(s, "Player not online.", NamedTextColor.RED); return true; }
            set.add(t.getUniqueId());
            pl.saveAllies();
            msg(s, "Added " + t.getName() + " as an ally. Your abilities now help them and skip them.", NamedTextColor.GREEN);
        } else if (a[0].equalsIgnoreCase("remove")) {
            OfflinePlayer t = Bukkit.getOfflinePlayer(a[1]);
            set.remove(t.getUniqueId());
            pl.saveAllies();
            msg(s, "Removed " + a[1] + " from your allies.", NamedTextColor.GREEN);
        } else msg(s, "/ally <add|remove|list> [player]", NamedTextColor.YELLOW);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        List<String> out = new ArrayList<>();
        if (cmd.getName().equalsIgnoreCase("ally")) {
            if (a.length == 1) out.addAll(List.of("add", "remove", "list"));
            else if (a.length == 2) for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        } else if (s.hasPermission("charms.admin")) {
            if (a.length == 1) out.addAll(List.of("give", "list", "reset"));
            else if (a.length == 2 && a[0].equalsIgnoreCase("give")) for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
            else if (a.length == 2 && a[0].equalsIgnoreCase("reset")) for (Charm c : pl.registry.all()) out.add(c.id);
            else if (a.length == 3 && a[0].equalsIgnoreCase("give")) { out.add("all"); for (Charm c : pl.registry.all()) out.add(c.id); }
            else if (a.length == 4) out.add("--force");
        }
        String last = a.length == 0 ? "" : a[a.length - 1].toLowerCase();
        out.removeIf(x -> !x.toLowerCase().startsWith(last));
        return out;
    }
}
