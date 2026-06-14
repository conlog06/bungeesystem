package de.crafterteam.crafterbridge.spigot.commands;

import de.crafterteam.crafterbridge.spigot.CrafterBridgeSpigot;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ServerSpigotCommand implements CommandExecutor {

    private final CrafterBridgeSpigot plugin;

    public ServerSpigotCommand(CrafterBridgeSpigot plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cNur für Spieler.");
            return true;
        }
        if (args.length == 0) {
            player.sendMessage("§cUsage: /server <servername>");
            return true;
        }
        plugin.getMessenger().connectPlayerToServer(player, args[0]);
        return true;
    }
}
