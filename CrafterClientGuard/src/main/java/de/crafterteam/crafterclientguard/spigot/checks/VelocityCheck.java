package de.crafterteam.crafterclientguard.spigot.checks;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class VelocityCheck extends AbstractCheck {
    private final Map<UUID, Long> lastKnockback = new ConcurrentHashMap<>();

    public VelocityCheck(CrafterClientGuardSpigot plugin) { super(plugin, "Velocity"); }

    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (isExempt(player)) return;
        lastKnockback.put(player.getUniqueId(), System.currentTimeMillis());
    }

    public void onMove(Player player, double velocityY) {
        if (isExempt(player)) return;
        Long kb = lastKnockback.get(player.getUniqueId());
        if (kb == null) return;
        long since = System.currentTimeMillis() - kb;
        if (since < 200 && since > 30) {
            double minY = plugin.getConfig().getDouble("checks.Velocity.min-knockback-y", 0.2);
            if (velocityY < minY) {
                flag(player, String.format("Low KB Y=%.3f after %dms", velocityY, since));
            }
        }
    }
}
