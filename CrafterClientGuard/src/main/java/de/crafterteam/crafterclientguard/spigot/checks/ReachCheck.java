package de.crafterteam.crafterclientguard.spigot.checks;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class ReachCheck extends AbstractCheck {

    public ReachCheck(CrafterClientGuardSpigot plugin) {
        super(plugin, "Reach");
    }

    public void onAttack(Player attacker, Entity target) {
        if (isExempt(attacker)) return;
        double dist = attacker.getLocation().distance(target.getLocation());
        double maxReach = plugin.getConfig().getDouble("checks.Reach.max-distance", 3.5);
        if (dist > maxReach) {
            flag(attacker, String.format("Distance %.2f > %.2f", dist, maxReach));
        }
    }
}
