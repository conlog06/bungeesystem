package de.crafterteam.crafterbridge.bungee.listeners;

import de.crafterteam.crafterbridge.bungee.CrafterBridgeBungee;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

public class PlayerDisconnectListener implements Listener {

    private final CrafterBridgeBungee plugin;

    public PlayerDisconnectListener(CrafterBridgeBungee plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDisconnect(PlayerDisconnectEvent event) {
        plugin.getServerManager().removeLastServer(event.getPlayer().getUniqueId());
    }
}
