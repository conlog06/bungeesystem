package de.crafterteam.crafterclientguard.bungee.manager;

import de.crafterteam.crafterclientguard.bungee.CrafterClientGuardBungee;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import java.util.*;

public class ModCheckManager {

    private final CrafterClientGuardBungee plugin;

    // Globally illegal mods regardless of client
    private static final Set<String> ILLEGAL_MODS = Set.of(
        // Combat hacks
        "killaura", "kill_aura", "forcefield", "aimbot", "auto_clicker", "autoclicker",
        "reach", "velocity", "antikb", "noknockback", "no_knockback",
        // Movement hacks
        "fly", "speed", "bhop", "bunny_hop", "step", "nofall", "no_fall",
        "fastbridge", "fast_bridge", "scaffold", "noclip", "no_clip", "freecam",
        // Visual hacks
        "xray", "wallhack", "esp", "tracers", "chams",
        // Misc hacks
        "baritone", "impact", "wurst", "huzuni", "liquidbounce", "meteor",
        "aristois", "future", "novoline", "sigma", "remix", "rise"
    );

    // Mods that can be blocked per server config
    private final Map<String, List<String>> serverBlockedMods = new HashMap<>();

    public ModCheckManager(CrafterClientGuardBungee plugin) {
        this.plugin = plugin;
        loadBlockedMods();
    }

    private void loadBlockedMods() {
        // Load from config: server-blocked-mods section
        // e.g., bedwars: [autogg, autoclicker-labymod]
        net.md_5.bungee.config.Configuration section =
            plugin.getConfiguration().getSection("server-blocked-mods");
        if (section != null) {
            for (String server : section.getKeys()) {
                serverBlockedMods.put(server, section.getStringList(server));
            }
        }
    }

    /**
     * Check a list of mod names against the blacklist.
     * Returns list of violations found.
     */
    public List<String> checkMods(List<String> mods, String server) {
        List<String> violations = new ArrayList<>();
        List<String> blocked = serverBlockedMods.getOrDefault(server, List.of());

        for (String mod : mods) {
            String modLower = mod.toLowerCase().replaceAll("[-_ ]", "");
            if (ILLEGAL_MODS.contains(modLower)) {
                violations.add(mod + " §8[§cIllegal§8]");
            }
            for (String blockedMod : blocked) {
                if (modLower.contains(blockedMod.toLowerCase().replaceAll("[-_ ]", ""))) {
                    violations.add(mod + " §8[§6Server-Verboten§8]");
                    break;
                }
            }
        }
        return violations;
    }

    /**
     * Called when a player is found with illegal mods.
     * Notifies admins and optionally kicks.
     */
    public void handleViolation(ProxiedPlayer player, ClientData data) {
        String adminPerm = plugin.getConfiguration().getString("admin-permission",
            "crafterteam.clientguard.admin");
        String msg = ChatColor.translateAlternateColorCodes('&',
            "&8[&cClientGuard&8] &e" + player.getName() +
            " &7verwendet verbotene Mods: &c" +
            String.join(", ", data.getBlockedMods()));

        for (ProxiedPlayer p : ProxyServer.getInstance().getPlayers()) {
            if (p.hasPermission(adminPerm)) {
                p.sendMessage(new TextComponent(msg));
            }
        }

        plugin.getLogger().warning("VIOLATION: " + player.getName() +
            " - " + data.getBlockedMods());

        if (plugin.getConfiguration().getBoolean("auto-kick-illegal-mods", false)) {
            player.disconnect(new TextComponent(ChatColor.translateAlternateColorCodes('&',
                "&cDu wurdest wegen unerlaubter Modifikationen gekickt.")));
        }
    }

    public boolean isIllegalMod(String modName) {
        return ILLEGAL_MODS.contains(modName.toLowerCase().replaceAll("[-_ ]", ""));
    }

    // ─── Client-specific addon blocklists ─────────────────────────────────────

    /**
     * LabyMod addons that should be disabled (configurable).
     */
    public List<String> getBlockedLabyModAddons() {
        return plugin.getConfiguration().getStringList("blocked-labymod-addons");
    }

    public List<String> getBlockedBadlionMods() {
        return plugin.getConfiguration().getStringList("blocked-badlion-mods");
    }

    public List<String> getBlockedLunarMods() {
        return plugin.getConfiguration().getStringList("blocked-lunar-mods");
    }
}
