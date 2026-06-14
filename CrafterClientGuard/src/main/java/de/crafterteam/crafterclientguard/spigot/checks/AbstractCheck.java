package de.crafterteam.crafterclientguard.spigot.checks;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.entity.Player;

public abstract class AbstractCheck {

    protected final CrafterClientGuardSpigot plugin;
    private final String name;

    protected AbstractCheck(CrafterClientGuardSpigot plugin, String name) {
        this.plugin = plugin;
        this.name = name;
    }

    public String getName() { return name; }

    protected void flag(Player player, String details) {
        plugin.getViolationManager().addViolation(player, name, details);
    }

    protected boolean isExempt(Player player) {
        return player.hasPermission("crafterteam.clientguard.bypass") ||
               player.hasPermission("crafterteam.admin");
    }

    protected long getLastFlag(Player player) {
        return plugin.getViolationManager().getLastFlagTime(player.getUniqueId(), name);
    }
}
