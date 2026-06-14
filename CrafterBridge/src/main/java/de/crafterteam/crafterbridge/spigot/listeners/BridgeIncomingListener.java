package de.crafterteam.crafterbridge.spigot.listeners;

import de.crafterteam.crafterbridge.spigot.CrafterBridgeSpigot;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.*;

public class BridgeIncomingListener implements PluginMessageListener {

    private final CrafterBridgeSpigot plugin;

    public BridgeIncomingListener(CrafterBridgeSpigot plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!channel.equals("crafterteam:bridge")) return;
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(message));
            String action = in.readUTF();
            // Add additional incoming actions here as needed
            plugin.getLogger().info("Incoming bridge message: " + action);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
