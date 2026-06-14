package de.crafterteam.crafterclientguard.spigot.checks;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SpeedCheck extends AbstractCheck {

    private final Map<UUID, Location> lastLoc = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastCheck = new ConcurrentHashMap<>();

    public SpeedCheck(CrafterClientGuardSpigot plugin) {
        super(plugin, "Speed");
    }

    public void onMove(Player player) {
        if (isExempt(player)) return;
        if (player.isInsideVehicle() || player.isGliding()) return;

        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        Location prev = lastLoc.get(uuid);
        Long lastTime = lastCheck.get(uuid);

        if (prev != null && lastTime != null) {
            long delta = now - lastTime;
            if (delta > 0 && delta < 200) {
                double dist = player.getLocation().distanceSquared(prev);
                dist = Math.sqrt(dist);
                double speed = dist / (delta / 1000.0);

                // Base: walk ~4.3, sprint ~5.6 b/s; with speed effect each amp adds ~2.6
                double maxSpeed = 6.5;
                if (player.hasPotionEffect(PotionEffectType.SPEED)) {
                    int amp = player.getPotionEffect(PotionEffectType.SPEED).getAmplifier();
                    maxSpeed += (amp + 1) * 2.6;
                }
                // XZ only — ignore Y
                double dx = player.getLocation().getX() - prev.getX();
                double dz = player.getLocation().getZ() - prev.getZ();
                double xzSpeed = Math.sqrt(dx * dx + dz * dz) / (delta / 1000.0);

                if (xzSpeed > maxSpeed) {
                    flag(player, String.format("XZ Speed %.2f b/s > %.2f", xzSpeed, maxSpeed));
                }
            }
        }

        lastLoc.put(uuid, player.getLocation().clone());
        lastCheck.put(uuid, now);
    }

    public void clearPlayer(UUID uuid) {
        lastLoc.remove(uuid);
        lastCheck.remove(uuid);
    }
}
