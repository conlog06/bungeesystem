package de.crafterteam.crafterbridge.spigot;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.*;

public class BridgeMessenger {

    private final JavaPlugin plugin;

    public BridgeMessenger(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Tell BungeeCord this server is about to restart.
     * BungeeCord will evacuate all players to lobby and block new connections.
     */
    public void sendRestartWarn(String serverName) {
        sendViaAny("RESTART_WARN", serverName);
    }

    /**
     * Tell BungeeCord this server finished restarting and is ready.
     */
    public void sendRestartDone(String serverName) {
        sendViaAny("RESTART_DONE", serverName);
    }

    /**
     * Ask BungeeCord to connect a player to another server.
     */
    public void connectPlayerToServer(Player player, String serverName) {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bos);
            out.writeUTF("CONNECT_PLAYER");
            out.writeUTF(player.getName());
            out.writeUTF(serverName);
            player.sendPluginMessage(plugin, "crafterteam:bridge", bos.toByteArray());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Ask BungeeCord to send a player to lobby.
     */
    public void sendPlayerToLobby(Player player) {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bos);
            out.writeUTF("SEND_TO_LOBBY");
            out.writeUTF(player.getName());
            player.sendPluginMessage(plugin, "crafterteam:bridge", bos.toByteArray());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Send a plugin message using any online player as conduit.
     * Plugin messages in BungeeCord require a player to forward through.
     */
    private void sendViaAny(String action, String serverName) {
        if (plugin.getServer().getOnlinePlayers().isEmpty()) return;
        Player conduit = plugin.getServer().getOnlinePlayers().iterator().next();
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bos);
            out.writeUTF(action);
            out.writeUTF(serverName);
            conduit.sendPluginMessage(plugin, "crafterteam:bridge", bos.toByteArray());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
