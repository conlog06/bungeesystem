package de.crafterteam.crafterclientguard.spigot.listeners;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class FabricModDetector implements Listener {

    private final CrafterClientGuardSpigot plugin;

    public FabricModDetector(CrafterClientGuardSpigot plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // Request mod data from BungeeCord after a short delay (channels need to register)
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            try {
                java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                java.io.DataOutputStream out = new java.io.DataOutputStream(bos);
                out.writeUTF("REQUEST_MOD_DATA");
                out.writeUTF(player.getName());
                player.sendPluginMessage(plugin, "crafterteam:clientguard", bos.toByteArray());
            } catch (java.io.IOException e) {
                e.printStackTrace();
            }
        }, 40L);
    }
}
