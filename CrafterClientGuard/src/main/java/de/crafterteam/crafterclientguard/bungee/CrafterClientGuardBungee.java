package de.crafterteam.crafterclientguard.bungee;

import de.crafterteam.crafterclientguard.bungee.commands.ClientCheckCommand;
import de.crafterteam.crafterclientguard.bungee.listeners.ClientGuardMessageListener;
import de.crafterteam.crafterclientguard.bungee.listeners.LoginListener;
import de.crafterteam.crafterclientguard.bungee.manager.ClientDataManager;
import de.crafterteam.crafterclientguard.bungee.manager.ModCheckManager;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.config.Configuration;
import net.md_5.bungee.config.ConfigurationProvider;
import net.md_5.bungee.config.YamlConfiguration;

import java.io.*;
import java.nio.file.Files;

public class CrafterClientGuardBungee extends Plugin {

    private static CrafterClientGuardBungee instance;
    private Configuration config;
    private ClientDataManager clientDataManager;
    private ModCheckManager modCheckManager;

    @Override
    public void onEnable() {
        instance = this;
        loadConfig();
        this.clientDataManager = new ClientDataManager(this);
        this.modCheckManager = new ModCheckManager(this);

        getProxy().getPluginManager().registerListener(this, new ClientGuardMessageListener(this));
        getProxy().getPluginManager().registerListener(this, new LoginListener(this));
        getProxy().getPluginManager().registerCommand(this, new ClientCheckCommand(this));

        getProxy().registerChannel("crafterteam:clientguard");
        getProxy().registerChannel("fabric-screen-handler-api-v1:open_screen");

        // Register Labymod, Badlion, Lunar etc. channels for detection
        getProxy().registerChannel("labymod3:main");
        getProxy().registerChannel("badlion:mods");
        getProxy().registerChannel("lunarclient:pm");
        getProxy().registerChannel("feather:hello");
        getProxy().registerChannel("norisk:main");

        getLogger().info("CrafterClientGuard gestartet!");
    }

    private void loadConfig() {
        if (!getDataFolder().exists()) getDataFolder().mkdir();
        File file = new File(getDataFolder(), "config.yml");
        if (!file.exists()) {
            try (InputStream in = getResourceAsStream("guard-config.yml")) {
                Files.copy(in, file.toPath());
            } catch (IOException e) { e.printStackTrace(); }
        }
        try {
            config = ConfigurationProvider.getProvider(YamlConfiguration.class).load(file);
        } catch (IOException e) { e.printStackTrace(); }
    }

    public Configuration getConfiguration() { return config; }
    public ClientDataManager getClientDataManager() { return clientDataManager; }
    public ModCheckManager getModCheckManager() { return modCheckManager; }
    public static CrafterClientGuardBungee getInstance() { return instance; }
}
