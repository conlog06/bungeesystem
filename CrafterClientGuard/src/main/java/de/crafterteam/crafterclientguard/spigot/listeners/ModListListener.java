package de.crafterteam.crafterclientguard.spigot.listeners;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class ModListListener implements PluginMessageListener {

    private final CrafterClientGuardSpigot plugin;

    public ModListListener(CrafterClientGuardSpigot plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!channel.equals("minecraft:register")) return;

        // The register channel contains null-separated list of channel names
        String raw = new String(message, StandardCharsets.UTF_8);
        String[] channels = raw.split("\0");

        List<String> mods = new ArrayList<>();
        for (String ch : channels) {
            if (!ch.startsWith("minecraft:") && !ch.startsWith("crafterteam:")) {
                mods.add(ch);
            }
        }

        if (mods.isEmpty()) return;

        // Forward to BungeeCord for checking
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bos);
            out.writeUTF("MOD_LIST");
            out.writeUTF(player.getName());
            out.writeInt(mods.size());
            for (String mod : mods) out.writeUTF(mod);
            player.sendPluginMessage(plugin, "crafterteam:clientguard", bos.toByteArray());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
