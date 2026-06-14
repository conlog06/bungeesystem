package de.crafterteam.crafterclientguard.spigot.manager;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ViolationManager {

    private final CrafterClientGuardSpigot plugin;
    // player uuid → check name → violation count
    private final Map<UUID, Map<String, Integer>> violations = new ConcurrentHashMap<>();
    // player uuid → last flagged time per check
    private final Map<UUID, Map<String, Long>> lastFlag = new ConcurrentHashMap<>();

    public ViolationManager(CrafterClientGuardSpigot plugin) {
        this.plugin = plugin;
    }

    /**
     * Add a violation for a player on a specific check.
     * @param player The player
     * @param checkName The check that flagged
     * @param details Description of the flag
     * @return The new VL count
     */
    public int addViolation(Player player, String checkName, String details) {
        Map<String, Integer> playerVls = violations.computeIfAbsent(
            player.getUniqueId(), k -> new ConcurrentHashMap<>());
        Map<String, Long> playerFlags = lastFlag.computeIfAbsent(
            player.getUniqueId(), k -> new ConcurrentHashMap<>());

        int vl = playerVls.merge(checkName, 1, Integer::sum);
        playerFlags.put(checkName, System.currentTimeMillis());

        int notifyVl = plugin.getConfig().getInt("checks." + checkName + ".notify-vl", 5);
        int kickVl = plugin.getConfig().getInt("checks." + checkName + ".kick-vl", 20);
        int banVl = plugin.getConfig().getInt("checks." + checkName + ".ban-vl", 50);

        // Log to console
        plugin.getLogger().info("[AntiHack] " + player.getName() + " flagged " + checkName +
            " (VL:" + vl + ") — " + details);

        // Notify admins
        if (vl >= notifyVl) {
            notifyAdmins(player, checkName, vl, details);
        }

        // Kick
        if (vl >= kickVl && vl < banVl) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    player.kickPlayer("§cVerdächtiges Verhalten erkannt.\n§7Bitte verbinde dich erneut.");
                    resetViolations(player.getUniqueId(), checkName);
                }
            });
        }

        // Ban
        if (vl >= banVl) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    Bukkit.getBanList(org.bukkit.BanList.Type.NAME)
                        .addBan(player.getName(),
                            "§cAutomatisch gebannt wegen " + checkName + ".",
                            null, "CrafterClientGuard");
                    player.kickPlayer("§cDu wurdest automatisch gebannt.\n§7Grund: " + checkName);
                    notifyAdmins(player, checkName + " §c[AUTO-BAN]", vl, details);
                }
            });
        }

        return vl;
    }

    private void notifyAdmins(Player player, String check, int vl, String details) {
        String msg = "§8[§cAntiHack§8] §e" + player.getName() + " §7flagged §f" + check +
            " §8(VL:§c" + vl + "§8) §8— §7" + details;
        for (Player admin : Bukkit.getOnlinePlayers()) {
            if (admin.hasPermission("crafterteam.clientguard.admin")) {
                admin.sendMessage(msg);
            }
        }
    }

    public int getViolations(UUID uuid, String checkName) {
        return violations.getOrDefault(uuid, Map.of()).getOrDefault(checkName, 0);
    }

    public void resetViolations(UUID uuid, String checkName) {
        Map<String, Integer> map = violations.get(uuid);
        if (map != null) map.put(checkName, 0);
    }

    public void clearPlayer(UUID uuid) {
        violations.remove(uuid);
        lastFlag.remove(uuid);
    }

    public long getLastFlagTime(UUID uuid, String checkName) {
        return lastFlag.getOrDefault(uuid, Map.of()).getOrDefault(checkName, 0L);
    }
}
