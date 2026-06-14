package de.crafterteam.crafterbridge.bungee.manager;

import de.crafterteam.crafterbridge.bungee.CrafterBridgeBungee;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.config.ServerInfo;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class ServerManager {

    private final CrafterBridgeBungee plugin;
    // Servers that are currently restarting — players on them get sent to lobby
    private final Set<String> restartingServers = ConcurrentHashMap.newKeySet();
    // Track which server each player came from (for reconnect)
    private final Map<UUID, String> lastServer = new ConcurrentHashMap<>();

    public ServerManager(CrafterBridgeBungee plugin) {
        this.plugin = plugin;
    }

    /**
     * Mark a server as restarting. All players will be moved to lobby.
     * Automatically un-marks the server after the configured timeout.
     */
    public void markRestarting(String serverName) {
        restartingServers.add(serverName);
        plugin.getLogger().info("Server " + serverName + " marked as restarting — redirecting players to lobby.");

        long timeout = plugin.getConfiguration().getLong("restart-timeout-seconds", 120);
        ProxyServer.getInstance().getScheduler().schedule(plugin, () -> {
            restartingServers.remove(serverName);
            plugin.getLogger().info("Server " + serverName + " restart timeout cleared.");
        }, timeout, TimeUnit.SECONDS);
    }

    public boolean isRestarting(String serverName) {
        return restartingServers.contains(serverName);
    }

    public void removeRestarting(String serverName) {
        restartingServers.remove(serverName);
    }

    /**
     * Send a player to the lobby. If no lobby is available, they stay connected
     * but receive a message — they are NEVER kicked.
     */
    public void sendToLobby(ProxiedPlayer player) {
        String lobbyName = plugin.getConfiguration().getString("lobby-server", "lobby");
        ServerInfo lobby = ProxyServer.getInstance().getServerInfo(lobbyName);

        if (lobby == null) {
            player.sendMessage(ColorUtil.color("&cDie Lobby ist aktuell nicht erreichbar. Bitte warte kurz."));
            // Retry after 5 seconds
            ProxyServer.getInstance().getScheduler().schedule(plugin, () -> {
                if (player.isConnected()) sendToLobby(player);
            }, 5, TimeUnit.SECONDS);
            return;
        }

        // Don't move if already on lobby
        if (player.getServer() != null && player.getServer().getInfo().getName().equalsIgnoreCase(lobbyName)) {
            return;
        }

        player.connect(lobby);
        player.sendMessage(ColorUtil.color(
            plugin.getConfiguration().getString("messages.sent-to-lobby",
                "&aServer wird neu gestartet — du wurdest zur Lobby geschickt.")));
    }

    /**
     * Move all players currently on a server to lobby.
     */
    public void evacuateServer(String serverName) {
        ServerInfo server = ProxyServer.getInstance().getServerInfo(serverName);
        if (server == null) return;

        // Copy list to avoid ConcurrentModificationException
        new ArrayList<>(server.getPlayers()).forEach(this::sendToLobby);
    }

    public void setLastServer(UUID uuid, String serverName) {
        lastServer.put(uuid, serverName);
    }

    public String getLastServer(UUID uuid) {
        return lastServer.get(uuid);
    }

    public void removeLastServer(UUID uuid) {
        lastServer.remove(uuid);
    }

    /**
     * Connect a player to a named server by config alias or BungeeCord name.
     * Returns false if the server was not found.
     */
    public boolean connectPlayer(ProxiedPlayer player, String serverNameOrAlias) {
        // Check aliases first
        String resolved = plugin.getConfiguration().getString("server-aliases." + serverNameOrAlias.toLowerCase(), serverNameOrAlias);
        ServerInfo target = ProxyServer.getInstance().getServerInfo(resolved);
        if (target == null) return false;

        if (isRestarting(resolved)) {
            player.sendMessage(ColorUtil.color("&cDieser Server wird gerade neu gestartet. Bitte versuche es in Kürze erneut."));
            return true; // handled, just not connected
        }

        player.connect(target);
        return true;
    }

    /**
     * Get all public servers defined in config (for /server list).
     */
    public List<String> getPublicServers() {
        return plugin.getConfiguration().getStringList("public-servers");
    }
}
