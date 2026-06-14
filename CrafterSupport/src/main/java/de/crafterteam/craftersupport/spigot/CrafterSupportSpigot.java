package de.crafterteam.craftersupport.spigot;

import de.crafterteam.craftersupport.spigot.commands.ReportSpigotCommand;
import de.crafterteam.craftersupport.spigot.commands.SupportAdminCommand;
import de.crafterteam.craftersupport.spigot.gui.SupportGuiManager;
import de.crafterteam.craftersupport.spigot.listeners.SupportGuiListener;
import de.crafterteam.craftersupport.spigot.listeners.SupportIncomingListener;
import org.bukkit.plugin.java.JavaPlugin;

public class CrafterSupportSpigot extends JavaPlugin {

    private static CrafterSupportSpigot instance;
    private SupportGuiManager guiManager;
    private SupportMessenger messenger;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.guiManager = new SupportGuiManager(this);
        this.messenger = new SupportMessenger(this);

        getServer().getMessenger().registerOutgoingPluginChannel(this, "crafterteam:support");
        getServer().getMessenger().registerIncomingPluginChannel(this, "crafterteam:support",
            new SupportIncomingListener(this));

        getServer().getPluginManager().registerEvents(new SupportGuiListener(this), this);

        getCommand("report").setExecutor(new ReportSpigotCommand(this));
        getCommand("melden").setExecutor(new ReportSpigotCommand(this));
        getCommand("reports").setExecutor(new SupportAdminCommand(this));

        getLogger().info("CrafterSupport Spigot gestartet!");
    }

    public SupportGuiManager getGuiManager() { return guiManager; }
    public SupportMessenger getSupportMessenger() { return messenger; }
    public static CrafterSupportSpigot getInstance() { return instance; }
}
