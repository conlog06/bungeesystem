package de.crafterteam.crafterclientguard.spigot.manager;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import de.crafterteam.crafterclientguard.spigot.checks.AbstractCheck;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class AntiHackManager {

    private final CrafterClientGuardSpigot plugin;
    private final List<AbstractCheck> checks = new ArrayList<>();

    public AntiHackManager(CrafterClientGuardSpigot plugin) {
        this.plugin = plugin;
    }

    public void registerCheck(AbstractCheck check) {
        if (plugin.getConfig().getBoolean("checks." + check.getName() + ".enabled", true)) {
            checks.add(check);
            plugin.getLogger().info("Registered check: " + check.getName());
        }
    }

    public List<AbstractCheck> getChecks() { return checks; }

    public AbstractCheck getCheck(String name) {
        return checks.stream().filter(c -> c.getName().equals(name)).findFirst().orElse(null);
    }
}
