package de.crafterteam.crafterbridge.bungee.listeners;

import de.crafterteam.crafterbridge.bungee.CrafterBridgeBungee;
import de.crafterteam.crafterbridge.bungee.manager.ColorUtil;
import de.crafterteam.crafterbridge.bungee.manager.ServerManager;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.event.ServerConnectEvent;
import net.md_5.bungee.api.event.ServerConnectedEvent;
import net.md_5.bungee.api.event.ServerKickEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;
import net.md_5.bungee.event.EventPriority;

public class ServerSwitchListener implements Listener {

    private final CrafterBridgeBungee plugin;
    private final ServerManager serverManager;

    public ServerSwitchListener(CrafterBridgeBungee plugin) {
        this.plugin = plugin;
        this.serverManager = plugin.getServerManager();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onServerKick(ServerKickEvent event) {
        String kickedFrom = event.getKickedFrom().getName();
        String lobbyName = plugin.getConfiguration().getString("lobby-server", "lobby");

        if (kickedFrom.equalsIgnoreCase(lobbyName)) return;

        net.md_5.bungee.api.config.ServerInfo lobby =
            net.md_5.bungee.api.ProxyServer.getInstance().getServerInfo(lobbyName);

        if (lobby != null) {
            event.setCancelServer(lobby);
            event.setCancelled(true);

            // Fix: BaseComponent.toPlainText() ist static in neueren BungeeCord-Versionen
            String kickReason = "";
            BaseComponent[] components = event.getKickReasonComponent();
            if (components != null) {
                kickReason = ChatColor.stripColor(BaseComponent.toPlainText(components));
            }

            boolean isRestart = kickReason.isEmpty()
                || kickReason.toLowerCase().contains("restart")
                || kickReason.toLowerCase().contains("neustart")
                || kickReason.toLowerCase().contains("end of stream")
                || kickReason.toLowerCase().contains("connection reset");

            if (isRestart) {
                serverManager.markRestarting(kickedFrom);
                String msg = plugin.getConfiguration().getString("messages.sent-to-lobby",
                    "&aDer Server &e{server} &awird neu gestartet. Du wurdest zur Lobby geschickt.");
                event.getPlayer().sendMessage(ColorUtil.color(msg.replace("{server}", kickedFrom)));
            } else {
                event.getPlayer().sendMessage(ColorUtil.color(
                    "&cDu wurdest von &e" + kickedFrom + " &cgekickt: &7" + kickReason));
            }
        }
    }

    @EventHandler
    public void onServerConnect(ServerConnectEvent event) {
        String target = event.getTarget().getName();
        if (serverManager.isRestarting(target)) {
            String lobbyName = plugin.getConfiguration().getString("lobby-server", "lobby");
            if (!target.equalsIgnoreCase(lobbyName)) {
                event.getPlayer().sendMessage(ColorUtil.color(
                    "&cDieser Server wird gerade neu gestartet. Bitte warte kurz."));
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onServerConnected(ServerConnectedEvent event) {
        serverManager.setLastServer(
            event.getPlayer().getUniqueId(),
            event.getServer().getInfo().getName());
    }
}
