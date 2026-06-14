package de.crafterteam.crafterclientguard.spigot;

import de.crafterteam.crafterclientguard.spigot.checks.*;
import de.crafterteam.crafterclientguard.spigot.listeners.*;
import de.crafterteam.crafterclientguard.spigot.manager.AntiHackManager;
import de.crafterteam.crafterclientguard.spigot.manager.ViolationManager;
import org.bukkit.plugin.java.JavaPlugin;

public class CrafterClientGuardSpigot extends JavaPlugin {

    private static CrafterClientGuardSpigot instance;
    private AntiHackManager antiHackManager;
    private ViolationManager violationManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.violationManager = new ViolationManager(this);
        this.antiHackManager = new AntiHackManager(this);

        // Register checks
        antiHackManager.registerCheck(new KillAuraCheck(this));
        antiHackManager.registerCheck(new ReachCheck(this));
        antiHackManager.registerCheck(new VelocityCheck(this));
        antiHackManager.registerCheck(new FlyCheck(this));
        antiHackManager.registerCheck(new SpeedCheck(this));
        antiHackManager.registerCheck(new ScaffoldCheck(this));
        antiHackManager.registerCheck(new AutoClickerCheck(this));
        antiHackManager.registerCheck(new NoFallCheck(this));

        // Listeners
        getServer().getPluginManager().registerEvents(new AntiHackListener(this), this);
        getServer().getPluginManager().registerEvents(new FabricModDetector(this), this);

        // Plugin messaging
        getServer().getMessenger().registerOutgoingPluginChannel(this, "crafterteam:clientguard");
        getServer().getMessenger().registerIncomingPluginChannel(this, "crafterteam:clientguard",
            new ClientGuardIncomingListener(this));

        // Register Forge/Fabric mod list channels for detection
        getServer().getMessenger().registerIncomingPluginChannel(this, "minecraft:register",
            new ModListListener(this));

        getLogger().info("CrafterClientGuard Spigot Anti-Hack gestartet!");
    }

    public AntiHackManager getAntiHackManager() { return antiHackManager; }
    public ViolationManager getViolationManager() { return violationManager; }
    public static CrafterClientGuardSpigot getInstance() { return instance; }
}
