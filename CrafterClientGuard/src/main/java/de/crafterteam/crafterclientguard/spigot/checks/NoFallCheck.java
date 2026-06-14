package de.crafterteam.crafterclientguard.spigot.checks;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class NoFallCheck extends AbstractCheck {

    private final Map<UUID, Double> lastHighY = new ConcurrentHashMap<>();
    private final Map<UUID, Double> lastGroundY = new ConcurrentHashMap<>();

    public NoFallCheck(CrafterClientGuardSpigot plugin) {
        super(plugin, "NoFall");
    }

    public void onMove(Player player) {
        if (isExempt(player)) return;
        if (player.hasPotionEffect(PotionEffectType.SLOW_FALLING)) return;
        if (player.isGliding() || player.isInsideVehicle()) return;

        UUID uuid = player.getUniqueId();
        double y = player.getLocation().getY();

        if (!player.isOnGround()) {
            // Track highest Y while airborne
            double current = lastHighY.getOrDefault(uuid, y);
            if (y > current) lastHighY.put(uuid, y);
        } else {
            // Landed
            Double highY = lastHighY.remove(uuid);
            if (highY != null) {
                double fallDist = highY - y;
                if (fallDist > 4.0 && player.getFallDistance() < 1.0) {
                    flag(player, String.format("Fell %.1f blocks but fallDistance=%.1f",
                        fallDist, player.getFallDistance()));
                }
            }
            lastGroundY.put(uuid, y);
        }
    }

    public void onFallDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (isExempt(player)) return;
        // If they're taking fall damage with no fall distance logged — suspicious
    }

    public void clearPlayer(UUID uuid) {
        lastHighY.remove(uuid);
        lastGroundY.remove(uuid);
    }
}
