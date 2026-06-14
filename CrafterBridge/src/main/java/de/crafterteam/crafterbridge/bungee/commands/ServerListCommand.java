package de.crafterteam.crafterbridge.bungee.commands;

import de.crafterteam.crafterbridge.bungee.CrafterBridgeBungee;
import de.crafterteam.crafterbridge.bungee.manager.ColorUtil;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.*;
import net.md_5.bungee.api.config.ServerInfo;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

import java.util.List;

public class ServerListCommand extends Command {

    private final CrafterBridgeBungee plugin;

    public ServerListCommand(CrafterBridgeBungee plugin) {
        super("server", null, "servers", "spielen");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ProxiedPlayer player)) {
            sender.sendMessage(ColorUtil.color("&cNur für Spieler."));
            return;
        }

        if (args.length >= 1) {
            String targetName = args[0].toLowerCase();
            boolean connected = plugin.getServerManager().connectPlayer(player, targetName);
            if (!connected) {
                player.sendMessage(ColorUtil.color("&cServer &e" + targetName + " &cnicht gefunden!"));
            }
            return;
        }

        List<String> publicServers = plugin.getServerManager().getPublicServers();

        player.sendMessage(ColorUtil.color("&8&m                                        "));
        player.sendMessage(ColorUtil.color("  &b&lCrafterTeam &8\u00bb &7Server"));
        player.sendMessage(ColorUtil.color(" "));

        for (String serverName : publicServers) {
            ServerInfo info = ProxyServer.getInstance().getServerInfo(serverName);
            int online = info != null ? info.getPlayers().size() : 0;
            boolean restarting = plugin.getServerManager().isRestarting(serverName);
            String displayName = plugin.getConfiguration().getString(
                "server-display-names." + serverName, serverName);
            String status = restarting ? "&cRestart..." : "&a" + online + " online";

            TextComponent line = new TextComponent(
                ChatColor.translateAlternateColorCodes('&',
                    "  &8\u2022 &b" + displayName + " &8[" + status + "&8]"));

            if (!restarting && info != null) {
                line.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                    "/server " + serverName));
                // Fix: HoverEvent mit ComponentBuilder statt new BaseComponent[]{}
                line.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                    new ComponentBuilder(
                        ChatColor.translateAlternateColorCodes('&',
                            "&7Klicken um auf &b" + displayName + " &7zu joinen"))
                        .create()));
            }

            player.sendMessage(line);
        }

        player.sendMessage(ColorUtil.color(" "));
        player.sendMessage(ColorUtil.color("&8&m                                        "));
    }
}
