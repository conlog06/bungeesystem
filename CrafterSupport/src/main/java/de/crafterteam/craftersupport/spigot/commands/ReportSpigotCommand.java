package de.crafterteam.craftersupport.spigot.commands;

import de.crafterteam.craftersupport.spigot.CrafterSupportSpigot;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ReportSpigotCommand implements CommandExecutor {

    private final CrafterSupportSpigot plugin;

    public ReportSpigotCommand(CrafterSupportSpigot plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cNur für Spieler.");
            return true;
        }
        if (args.length == 0) {
            player.sendMessage("§cUsage: /report <Spieler>");
            return true;
        }
        // Check if target is online (proxy-wide via BungeeCord)
        plugin.getSupportMessenger().openReportGui(player, args[0]);
        player.sendMessage("§7Report-GUI wird geladen...");
        return true;
    }
}
