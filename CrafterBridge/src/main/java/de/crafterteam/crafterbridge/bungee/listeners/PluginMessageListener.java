package de.crafterteam.crafterbridge.bungee.listeners;

import de.crafterteam.crafterbridge.bungee.CrafterBridgeBungee;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.PluginMessageEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

import java.io.*;

public class PluginMessageListener implements Listener {

    private final CrafterBridgeBungee plugin;

    public PluginMessageListener(CrafterBridgeBungee plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPluginMessage(PluginMessageEvent event) {
        if (!event.getTag().equals("crafterteam:bridge")) return;

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(event.getData()));
            String action = in.readUTF();

            switch (action) {
                case "RESTART_WARN" -> {
                    // Spigot side sends this before restarting
                    String serverName = in.readUTF();
                    plugin.getServerManager().markRestarting(serverName);
                    plugin.getServerManager().evacuateServer(serverName);
                }
                case "RESTART_DONE" -> {
                    String serverName = in.readUTF();
                    plugin.getServerManager().removeRestarting(serverName);
                }
                case "CONNECT_PLAYER" -> {
                    // Connect a specific player to a server (from Spigot)
                    String playerName = in.readUTF();
                    String targetServer = in.readUTF();
                    ProxiedPlayer target = net.md_5.bungee.api.ProxyServer.getInstance().getPlayer(playerName);
                    if (target != null) {
                        plugin.getServerManager().connectPlayer(target, targetServer);
                    }
                }
                case "SEND_TO_LOBBY" -> {
                    String playerName = in.readUTF();
                    ProxiedPlayer target = net.md_5.bungee.api.ProxyServer.getInstance().getPlayer(playerName);
                    if (target != null) {
                        plugin.getServerManager().sendToLobby(target);
                    }
                }
            }
        } catch (IOException e) {
            plugin.getLogger().warning("PluginMessage parse error: " + e.getMessage());
        }
    }
}
