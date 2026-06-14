package de.crafterteam.crafterclientguard.bungee.listeners;

import de.crafterteam.crafterclientguard.bungee.CrafterClientGuardBungee;
import de.crafterteam.crafterclientguard.bungee.manager.ClientData;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.PluginMessageEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class ClientGuardMessageListener implements Listener {

    private final CrafterClientGuardBungee plugin;

    public ClientGuardMessageListener(CrafterClientGuardBungee plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPluginMessage(PluginMessageEvent event) {
        String channel = event.getTag();

        // ── LabyMod 3 Detection ────────────────────────────────────────────
        if (channel.equals("labymod3:main")) {
            handleLabyMod(event);
            return;
        }

        // ── Badlion Detection ─────────────────────────────────────────────
        if (channel.equals("badlion:mods")) {
            handleBadlion(event);
            return;
        }

        // ── Lunar Detection ───────────────────────────────────────────────
        if (channel.equals("lunarclient:pm")) {
            handleLunar(event);
            return;
        }

        // ── Internal ClientGuard channel from Spigot ──────────────────────
        if (channel.equals("crafterteam:clientguard")) {
            handleInternalMessage(event);
        }
    }

    private void handleLabyMod(PluginMessageEvent event) {
        if (!(event.getReceiver() instanceof ProxiedPlayer player)) return;
        ClientData data = plugin.getClientDataManager().get(player.getUniqueId());
        if (data == null) return;

        data.setClientType(ClientData.ClientType.LABYMOD);

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(event.getData()));
            String messageKey = in.readUTF();

            if (messageKey.equals("INFO")) {
                // LabyMod sends addon/mod list
                int addonCount = in.readInt();
                List<String> mods = new ArrayList<>();
                for (int i = 0; i < addonCount; i++) {
                    String addonId = in.readUTF();
                    boolean enabled = in.readBoolean();
                    if (enabled) mods.add(addonId);
                }

                // Check against blocklist
                List<String> blockedAddons = plugin.getModCheckManager().getBlockedLabyModAddons();
                for (String mod : mods) {
                    data.addMod(mod);
                    if (blockedAddons.stream().anyMatch(b -> mod.toLowerCase().contains(b.toLowerCase()))) {
                        data.addBlockedMod(mod);
                    }
                    if (plugin.getModCheckManager().isIllegalMod(mod)) {
                        data.addBlockedMod(mod);
                    }
                }

                // Send disable command back for blocked addons
                if (!data.getBlockedMods().isEmpty()) {
                    sendLabyModDisable(player, data.getBlockedMods());
                    plugin.getModCheckManager().handleViolation(player, data);
                }
            }
        } catch (IOException e) {
            // LabyMod format might differ — silently ignore parse errors
        }
    }

    private void sendLabyModDisable(ProxiedPlayer player, List<String> addonsToDisable) {
        for (String addon : addonsToDisable) {
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                DataOutputStream out = new DataOutputStream(bos);
                out.writeUTF("DISABLE_ADDON");
                out.writeUTF(addon);
                player.getServer().sendData("labymod3:main", bos.toByteArray());
            } catch (IOException e) { e.printStackTrace(); }
        }
    }

    private void handleBadlion(PluginMessageEvent event) {
        if (!(event.getReceiver() instanceof ProxiedPlayer player)) return;
        ClientData data = plugin.getClientDataManager().get(player.getUniqueId());
        if (data == null) return;

        data.setClientType(ClientData.ClientType.BADLION);

        // Badlion sends: {modName}:{enabled}:{category} pairs in a JSON-like format
        try {
            String payload = new String(event.getData());
            // Simple parse: split by newline or comma
            String[] parts = payload.split(",");
            List<String> blockedBadlion = plugin.getModCheckManager().getBlockedBadlionMods();
            for (String part : parts) {
                String modName = part.trim().split(":")[0];
                data.addMod(modName);
                if (blockedBadlion.stream().anyMatch(b -> modName.toLowerCase().contains(b.toLowerCase()))
                    || plugin.getModCheckManager().isIllegalMod(modName)) {
                    data.addBlockedMod(modName);
                }
            }
            if (!data.getBlockedMods().isEmpty()) {
                plugin.getModCheckManager().handleViolation(player, data);
            }
        } catch (Exception e) { /* silently ignore */ }
    }

    private void handleLunar(PluginMessageEvent event) {
        if (!(event.getReceiver() instanceof ProxiedPlayer player)) return;
        ClientData data = plugin.getClientDataManager().get(player.getUniqueId());
        if (data == null) return;

        data.setClientType(ClientData.ClientType.LUNAR);
        // Lunar Client sends mod list as protobuf — store raw detection
        // Basic: look for known hack identifiers in the raw payload
        String raw = new String(event.getData()).toLowerCase();
        List<String> blockedLunar = plugin.getModCheckManager().getBlockedLunarMods();
        for (String b : blockedLunar) {
            if (raw.contains(b.toLowerCase())) {
                data.addBlockedMod(b);
            }
        }
        if (!data.getBlockedMods().isEmpty()) {
            plugin.getModCheckManager().handleViolation(player, data);
        }
    }

    private void handleInternalMessage(PluginMessageEvent event) {
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(event.getData()));
            String action = in.readUTF();

            if (action.equals("MOD_LIST")) {
                String playerName = in.readUTF();
                ProxiedPlayer player = ProxyServer.getInstance().getPlayer(playerName);
                if (player == null) return;

                ClientData data = plugin.getClientDataManager().get(player.getUniqueId());
                if (data == null) return;

                int count = in.readInt();
                List<String> mods = new ArrayList<>();
                for (int i = 0; i < count; i++) mods.add(in.readUTF());

                String server = player.getServer() != null ?
                    player.getServer().getInfo().getName() : "unknown";
                List<String> violations = plugin.getModCheckManager().checkMods(mods, server);
                for (String v : violations) data.addBlockedMod(v);
                for (String m : mods) data.addMod(m);

                if (!violations.isEmpty()) {
                    plugin.getModCheckManager().handleViolation(player, data);
                }
            }
        } catch (IOException e) { e.printStackTrace(); }
    }
}
