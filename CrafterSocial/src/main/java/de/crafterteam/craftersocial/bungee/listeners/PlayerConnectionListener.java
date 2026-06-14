package de.crafterteam.craftersocial.bungee.listeners;

import de.crafterteam.craftersocial.bungee.CrafterSocialBungee;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.PostLoginEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

public class PlayerConnectionListener implements Listener {

    private final CrafterSocialBungee plugin;

    public PlayerConnectionListener(CrafterSocialBungee plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PostLoginEvent event) {
        String uuid = event.getPlayer().getUniqueId().toString();
        String name = event.getPlayer().getName();
        // Cache async
        plugin.getProxy().getScheduler().runAsync(plugin, () ->
            plugin.getDatabaseManager().upsertPlayerCache(uuid, name));
    }

    @EventHandler
    public void onLeave(PlayerDisconnectEvent event) {
        String uuid = event.getPlayer().getUniqueId().toString();
        // Notify online friends
        plugin.getProxy().getScheduler().runAsync(plugin, () -> {
            plugin.getFriendManager().getFriends(uuid).thenAccept(friends -> {
                for (String fUuid : friends) {
                    net.md_5.bungee.api.connection.ProxiedPlayer fp =
                        plugin.getProxy().getPlayer(java.util.UUID.fromString(fUuid));
                    if (fp != null) {
                        fp.sendMessage(new net.md_5.bungee.api.chat.TextComponent(
                            net.md_5.bungee.api.ChatColor.translateAlternateColorCodes('&',
                                "&8[&7Freunde&8] &c" + event.getPlayer().getName() + " &7hat das Netzwerk verlassen.")));
                    }
                }
            });
        });
    }
}
