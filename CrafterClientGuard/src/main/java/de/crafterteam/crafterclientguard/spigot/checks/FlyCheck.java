package de.crafterteam.crafterclientguard.spigot.checks;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class FlyCheck extends AbstractCheck {

    private final Map<UUID, Integer> airTicks = new ConcurrentHashMap<>();

    public FlyCheck(CrafterClientGuardSpigot plugin) {
        super(plugin, "Fly");
    }

    public void onMove(Player player) {
        if (isExempt(player)) return;
        if (player.getAllowFlight() || player.isFlying()) return;
        if (player.isGliding()) return;
        if (player.hasPotionEffect(PotionEffectType.SLOW_FALLING)) return;
        if (player.isInsideVehicle()) return;

        boolean onGround = player.isOnGround();
        double velY = player.getVelocity().getY();

        if (!onGround && velY >= -0.01 &&
            player.getLocation().subtract(0, 0.1, 0).getBlock().getType().isAir()) {
            int ticks = airTicks.merge(player.getUniqueId(), 1, Integer::sum);
            int max = plugin.getConfig().getInt("checks.Fly.max-air-ticks", 20);
            if (ticks > max) {
                flag(player, "Airborne " + ticks + " ticks, velY=" + String.format("%.3f", velY));
            }
        } else {
            airTicks.put(player.getUniqueId(), 0);
        }
    }

    public void clearPlayer(UUID uuid) {
        airTicks.remove(uuid);
    }
}
