package de.crafterteam.crafterclientguard.spigot.listeners;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.*;

public class ClientGuardIncomingListener implements PluginMessageListener {

    private final CrafterClientGuardSpigot plugin;

    public ClientGuardIncomingListener(CrafterClientGuardSpigot plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!channel.equals("crafterteam:clientguard")) return;
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(message));
            String action = in.readUTF();

            if (action.equals("REQUEST_MOD_DATA")) {
                String playerName = in.readUTF();
                // Forward mod list back to BungeeCord
                // This is a no-op on Spigot — the actual mod data comes via client channels
                plugin.getLogger().fine("Mod data request for " + playerName);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
