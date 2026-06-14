package de.crafterteam.crafterclientguard.bungee.listeners;

import de.crafterteam.crafterclientguard.bungee.CrafterClientGuardBungee;
import de.crafterteam.crafterclientguard.bungee.manager.ClientData;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.PostLoginEvent;
import net.md_5.bungee.api.event.ServerConnectedEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

import java.util.Collection;

public class LoginListener implements Listener {

    private final CrafterClientGuardBungee plugin;

    public LoginListener(CrafterClientGuardBungee plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPostLogin(PostLoginEvent event) {
        // Create client data entry
        plugin.getClientDataManager().getOrCreate(
            event.getPlayer().getUniqueId(),
            event.getPlayer().getName());
    }

    @EventHandler
    public void onServerConnected(ServerConnectedEvent event) {
        ClientData data = plugin.getClientDataManager().get(event.getPlayer().getUniqueId());
        if (data == null) return;

        // Detect client type from registered channels
        Collection<String> channels = event.getPlayer().getPendingConnection().getChannels();

        for (String ch : channels) {
            String lower = ch.toLowerCase();
            if (lower.contains("labymod")) {
                data.setClientType(ClientData.ClientType.LABYMOD);
            } else if (lower.contains("badlion")) {
                data.setClientType(ClientData.ClientType.BADLION);
            } else if (lower.contains("lunar") || lower.contains("lunarclient")) {
                data.setClientType(ClientData.ClientType.LUNAR);
            } else if (lower.contains("feather")) {
                data.setClientType(ClientData.ClientType.FEATHER);
            } else if (lower.contains("norisk")) {
                data.setClientType(ClientData.ClientType.NORISK);
            } else if (lower.contains("fabric")) {
                if (data.getClientType() == ClientData.ClientType.UNKNOWN) {
                    data.setClientType(ClientData.ClientType.FABRIC);
                }
            } else if (lower.contains("forge") || lower.contains("fml")) {
                if (data.getClientType() == ClientData.ClientType.UNKNOWN) {
                    data.setClientType(ClientData.ClientType.FORGE);
                }
            }
        }

        if (data.getClientType() == ClientData.ClientType.UNKNOWN) {
            data.setClientType(ClientData.ClientType.VANILLA);
        }

        plugin.getLogger().info(event.getPlayer().getName() + " joined with client: " +
            data.getClientType().name());

        // Request mod data from Spigot side
        requestModData(event);
    }

    private void requestModData(ServerConnectedEvent event) {
        // Send plugin message to Spigot to forward Labymod/Badlion mod data
        try {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream out = new java.io.DataOutputStream(bos);
            out.writeUTF("REQUEST_MOD_DATA");
            out.writeUTF(event.getPlayer().getName());
            event.getServer().sendData("crafterteam:clientguard", bos.toByteArray());
        } catch (java.io.IOException e) { e.printStackTrace(); }
    }

    @EventHandler
    public void onDisconnect(PlayerDisconnectEvent event) {
        plugin.getClientDataManager().remove(event.getPlayer().getUniqueId());
    }
}
