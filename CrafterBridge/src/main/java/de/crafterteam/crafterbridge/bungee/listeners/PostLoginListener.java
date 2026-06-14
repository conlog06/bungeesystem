package de.crafterteam.crafterbridge.bungee.listeners;

import de.crafterteam.crafterbridge.bungee.CrafterBridgeBungee;
import net.md_5.bungee.api.config.ServerInfo;
import net.md_5.bungee.api.event.PostLoginEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

public class PostLoginListener implements Listener {

    private final CrafterBridgeBungee plugin;

    public PostLoginListener(CrafterBridgeBungee plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPostLogin(PostLoginEvent event) {
        // BungeeCord handles the forced_host / priorities config,
        // but we make sure they land on lobby
        String lobbyName = plugin.getConfiguration().getString("lobby-server", "lobby");
        ServerInfo lobby = net.md_5.bungee.api.ProxyServer.getInstance().getServerInfo(lobbyName);
        if (lobby != null) {
            event.getPlayer().connect(lobby);
        }
    }
}
