package de.crafterteam.crafterbridge.bungee.commands;

import de.crafterteam.crafterbridge.bungee.CrafterBridgeBungee;
import de.crafterteam.crafterbridge.bungee.manager.ColorUtil;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

public class LobbyCommand extends Command {

    private final CrafterBridgeBungee plugin;

    public LobbyCommand(CrafterBridgeBungee plugin) {
        super("lobby", null, "hub", "l");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ProxiedPlayer player)) {
            sender.sendMessage(ColorUtil.color("&cNur für Spieler."));
            return;
        }

        String lobbyName = plugin.getConfiguration().getString("lobby-server", "lobby");
        if (player.getServer() != null && player.getServer().getInfo().getName().equalsIgnoreCase(lobbyName)) {
            player.sendMessage(ColorUtil.color("&cDu bist bereits in der Lobby!"));
            return;
        }

        plugin.getServerManager().sendToLobby(player);
        player.sendMessage(ColorUtil.color("&aDu wirst zur &bLobby &ateleportiert..."));
    }
}
