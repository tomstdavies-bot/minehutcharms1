package dev.charms;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class WeaponCommand implements CommandExecutor, TabCompleter {
    private final CharmsPlugin pl;

    public WeaponCommand(CharmsPlugin pl) { this.pl = pl; }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!s.hasPermission("charms.admin")) { s.sendMessage(Component.text("No permission.", NamedTextColor.RED)); return true; }
        if (a.length == 0 || a[0].equalsIgnoreCase("list")) {
            StringBuilder sb = new StringBuilder();
            for (Weapon w : pl.weapons.registry.all()) { if (sb.length() > 0) sb.append(", "); sb.append(w.id); }
            s.sendMessage(Component.text("Weapons: ", NamedTextColor.GOLD).append(Component.text(sb.toString(), NamedTextColor.WHITE)));
            s.sendMessage(Component.text("/weapon give <player> <id|all>", NamedTextColor.YELLOW));
            return true;
        }
        if (a[0].equalsIgnoreCase("give")) {
            if (a.length < 3) { s.sendMessage(Component.text("/weapon give <player> <id|all>", NamedTextColor.YELLOW)); return true; }
            Player t = Bukkit.getPlayerExact(a[1]);
            if (t == null) { s.sendMessage(Component.text("Player not online.", NamedTextColor.RED)); return true; }
            List<Weapon> list = new ArrayList<>();
            if (a[2].equalsIgnoreCase("all")) list.addAll(pl.weapons.registry.all());
            else {
                Weapon w = pl.weapons.registry.get(a[2]);
                if (w == null) { s.sendMessage(Component.text("Unknown weapon. Use /weapon list", NamedTextColor.RED)); return true; }
                list.add(w);
            }
            for (Weapon w : list) {
                for (ItemStack left : t.getInventory().addItem(pl.weapons.create(w)).values()) {
                    t.getWorld().dropItemNaturally(t.getLocation(), left);
                }
                s.sendMessage(Component.text("Gave " + w.name + " to " + t.getName(), TextColor.color(w.color)));
            }
            return true;
        }
        s.sendMessage(Component.text("/weapon <list|give>", NamedTextColor.YELLOW));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        List<String> out = new ArrayList<>();
        if (!s.hasPermission("charms.admin")) return out;
        if (a.length == 1) out.addAll(List.of("give", "list"));
        else if (a.length == 2 && a[0].equalsIgnoreCase("give")) for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        else if (a.length == 3 && a[0].equalsIgnoreCase("give")) { out.add("all"); for (Weapon w : pl.weapons.registry.all()) out.add(w.id); }
        String last = a.length == 0 ? "" : a[a.length - 1].toLowerCase();
        out.removeIf(x -> !x.toLowerCase().startsWith(last));
        return out;
    }
}
