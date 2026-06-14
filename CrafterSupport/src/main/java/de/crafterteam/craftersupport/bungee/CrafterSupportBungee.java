package de.crafterteam.craftersupport.bungee;

import de.crafterteam.craftersupport.bungee.commands.ReportCommand;
import de.crafterteam.craftersupport.bungee.listeners.SupportPluginMessageListener;
import de.crafterteam.craftersupport.bungee.manager.ReportManager;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.config.Configuration;
import net.md_5.bungee.config.ConfigurationProvider;
import net.md_5.bungee.config.YamlConfiguration;

import java.io.*;
import java.nio.file.Files;

public class CrafterSupportBungee extends Plugin {

    private static CrafterSupportBungee instance;
    private Configuration config;
    private ReportManager reportManager;

    @Override
    public void onEnable() {
        instance = this;
        loadConfig();
        this.reportManager = new ReportManager(this);

        getProxy().getPluginManager().registerListener(this, new SupportPluginMessageListener(this));
        getProxy().getPluginManager().registerCommand(this, new ReportCommand(this));

        getProxy().registerChannel("crafterteam:support");

        getLogger().info("CrafterSupport gestartet!");
    }

    private void loadConfig() {
        if (!getDataFolder().exists()) getDataFolder().mkdir();
        File file = new File(getDataFolder(), "config.yml");
        if (!file.exists()) {
            try (InputStream in = getResourceAsStream("support-config.yml")) {
                Files.copy(in, file.toPath());
            } catch (IOException e) { e.printStackTrace(); }
        }
        try {
            config = ConfigurationProvider.getProvider(YamlConfiguration.class).load(file);
        } catch (IOException e) { e.printStackTrace(); }
    }

    public Configuration getConfiguration() { return config; }
    public ReportManager getReportManager() { return reportManager; }
    public static CrafterSupportBungee getInstance() { return instance; }
}
