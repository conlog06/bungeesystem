package de.crafterteam.crafterbridge.spigot.commands;

import de.crafterteam.crafterbridge.spigot.CrafterBridgeSpigot;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LobbySpigotCommand implements CommandExecutor {

    private final CrafterBridgeSpigot plugin;

    public LobbySpigotCommand(CrafterBridgeSpigot plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cNur für Spieler.");
            return true;
        }
        plugin.getMessenger().sendPlayerToLobby(player);
        player.sendMessage("§aDu wirst zur §bLobby §ateleportiert...");
        return true;
    }
}
