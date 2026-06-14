package de.crafterteam.craftersupport.spigot.commands;

import de.crafterteam.craftersupport.spigot.CrafterSupportSpigot;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SupportAdminCommand implements CommandExecutor {

    private final CrafterSupportSpigot plugin;

    public SupportAdminCommand(CrafterSupportSpigot plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cNur für Spieler.");
            return true;
        }
        if (!player.hasPermission("crafterteam.support.admin")) {
            player.sendMessage("§cKeine Berechtigung.");
            return true;
        }
        plugin.getSupportMessenger().requestAdminGui(player);
        player.sendMessage("§7Admin-GUI wird geladen...");
        return true;
    }
}
