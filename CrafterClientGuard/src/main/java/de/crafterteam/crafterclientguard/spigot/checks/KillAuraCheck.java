package de.crafterteam.crafterclientguard.spigot.checks;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class KillAuraCheck extends AbstractCheck {

    // Track attack timestamps per player
    private final Map<UUID, List<Long>> attackTimes = new ConcurrentHashMap<>();
    // Track if player was looking at target when they attacked
    private final Map<UUID, Double> attackAngles = new ConcurrentHashMap<>();

    public KillAuraCheck(CrafterClientGuardSpigot plugin) {
        super(plugin, "KillAura");
    }

    /**
     * Called from AntiHackListener on EntityDamageByEntityEvent.
     */
    public void onAttack(Player attacker, Entity target) {
        if (isExempt(attacker)) return;
        if (!(target instanceof LivingEntity)) return;

        UUID uuid = attacker.getUniqueId();
        long now = System.currentTimeMillis();

        // ── Check A: Attack angle ────────────────────────────────────────
        // If player's eye direction doesn't point at target, it's KillAura
        double angle = getAngleToTarget(attacker, target);
        attackAngles.put(uuid, angle);

        double maxAngle = plugin.getConfig().getDouble("checks.KillAura.max-angle", 70.0);
        if (angle > maxAngle) {
            flag(attacker, String.format("Attack angle %.1f° > %.1f°", angle, maxAngle));
            return;
        }

        // ── Check B: Attack speed (CPS) ──────────────────────────────────
        List<Long> times = attackTimes.computeIfAbsent(uuid, k -> new ArrayList<>());
        times.add(now);
        times.removeIf(t -> now - t > 1000); // Keep only last 1 second

        int maxCps = plugin.getConfig().getInt("checks.KillAura.max-cps", 20);
        if (times.size() > maxCps) {
            flag(attacker, "CPS " + times.size() + " > " + maxCps + " in 1s");
        }

        // ── Check C: Multi-target aura (hitting through blocks/behind) ───
        // Handled in AntiHackListener by checking line of sight
    }

    private double getAngleToTarget(Player player, Entity target) {
        org.bukkit.util.Vector direction = player.getEyeLocation().getDirection().normalize();
        org.bukkit.util.Vector toTarget = target.getLocation().toVector()
            .subtract(player.getEyeLocation().toVector()).normalize();
        double dot = direction.dot(toTarget);
        dot = Math.max(-1, Math.min(1, dot));
        return Math.toDegrees(Math.acos(dot));
    }

    public void clearPlayer(UUID uuid) {
        attackTimes.remove(uuid);
        attackAngles.remove(uuid);
    }
}
