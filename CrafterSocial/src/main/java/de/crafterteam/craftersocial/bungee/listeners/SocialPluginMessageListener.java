package de.crafterteam.craftersocial.bungee.listeners;

import de.crafterteam.craftersocial.bungee.CrafterSocialBungee;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.PluginMessageEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

import java.io.*;

public class SocialPluginMessageListener implements Listener {

    private final CrafterSocialBungee plugin;

    public SocialPluginMessageListener(CrafterSocialBungee plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPluginMessage(PluginMessageEvent event) {
        if (!event.getTag().equals("crafterteam:social")) return;

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(event.getData()));
            String action = in.readUTF();

            switch (action) {
                case "CLAN_DEPOSIT_RESULT" -> {
                    String playerName = in.readUTF();
                    boolean success = in.readBoolean();
                    long amount = in.readLong();
                    String clanId = in.readUTF();
                    ProxiedPlayer player = ProxyServer.getInstance().getPlayer(playerName);
                    if (player == null) return;
                    if (success) {
                        plugin.getClanManager().depositToBank(clanId, amount);
                        player.sendMessage(c("&a" + amount + " Coins in die Clan-Bank eingezahlt."));
                        broadcastClan(clanId, "&e" + playerName + " &7hat &a" + amount + " &7Coins eingezahlt.");
                    } else {
                        player.sendMessage(c("&cNicht genug Coins."));
                    }
                }
                case "CLAN_WITHDRAW_RESULT" -> {
                    String playerName = in.readUTF();
                    boolean success = in.readBoolean();
                    long amount = in.readLong();
                    String clanId = in.readUTF();
                    ProxiedPlayer player = ProxyServer.getInstance().getPlayer(playerName);
                    if (player == null) return;
                    if (success) {
                        boolean withdrew = plugin.getClanManager().withdrawFromBank(clanId, amount);
                        if (withdrew) {
                            player.sendMessage(c("&a" + amount + " Coins aus der Clan-Bank abgehoben."));
                            broadcastClan(clanId, "&e" + playerName + " &7hat &c" + amount + " &7Coins abgehoben.");
                        } else {
                            player.sendMessage(c("&cNicht genug in der Clan-Bank."));
                        }
                    }
                }
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Social plugin message error: " + e.getMessage());
        }
    }

    private void broadcastClan(String clanId, String message) {
        for (var m : plugin.getClanManager().getMembers(clanId)) {
            ProxiedPlayer mp = ProxyServer.getInstance().getPlayer(java.util.UUID.fromString(m.uuid()));
            if (mp != null) mp.sendMessage(c("&8[&6Clan&8] &7" + message));
        }
    }

    private TextComponent c(String s) {
        return new TextComponent(net.md_5.bungee.api.ChatColor.translateAlternateColorCodes('&', s));
    }
}
