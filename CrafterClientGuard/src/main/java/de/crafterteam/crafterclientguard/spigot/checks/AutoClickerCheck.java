package de.crafterteam.crafterclientguard.spigot.checks;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class AutoClickerCheck extends AbstractCheck {

    private final Map<UUID, List<Long>> clicks = new ConcurrentHashMap<>();
    // Track inter-click intervals for variance detection
    private final Map<UUID, List<Long>> intervals = new ConcurrentHashMap<>();

    public AutoClickerCheck(CrafterClientGuardSpigot plugin) {
        super(plugin, "AutoClicker");
    }

    public void onClick(Player player) {
        if (isExempt(player)) return;

        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();

        List<Long> times = clicks.computeIfAbsent(uuid, k -> new ArrayList<>());
        List<Long> ivs = intervals.computeIfAbsent(uuid, k -> new ArrayList<>());

        if (!times.isEmpty()) {
            long interval = now - times.get(times.size() - 1);
            ivs.add(interval);
            if (ivs.size() > 20) ivs.remove(0);
        }

        times.add(now);
        times.removeIf(t -> now - t > 1000);

        int maxCps = plugin.getConfig().getInt("checks.AutoClicker.max-cps", 18);

        // ── Check A: Raw CPS ─────────────────────────────────────────────
        if (times.size() > maxCps) {
            flag(player, "CPS " + times.size() + " > " + maxCps);
            return;
        }

        // ── Check B: Inhuman consistency (variance too low = bot) ────────
        if (ivs.size() >= 15) {
            double avg = ivs.stream().mapToLong(l -> l).average().orElse(0);
            double variance = ivs.stream().mapToDouble(l -> Math.pow(l - avg, 2)).average().orElse(0);
            double stdDev = Math.sqrt(variance);

            double minStdDev = plugin.getConfig().getDouble("checks.AutoClicker.min-stddev-ms", 5.0);
            if (stdDev < minStdDev && avg < 70) { // clicking fast AND too consistently
                flag(player, String.format("AutoClicker stdDev=%.2fms avg=%.2fms", stdDev, avg));
            }
        }
    }

    public void clearPlayer(UUID uuid) {
        clicks.remove(uuid);
        intervals.remove(uuid);
    }
}
