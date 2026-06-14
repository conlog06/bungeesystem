package de.crafterteam.crafterbridge.bungee;

import de.crafterteam.crafterbridge.bungee.commands.*;
import de.crafterteam.crafterbridge.bungee.listeners.*;
import de.crafterteam.crafterbridge.bungee.manager.ServerManager;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.config.Configuration;
import net.md_5.bungee.config.ConfigurationProvider;
import net.md_5.bungee.config.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;

public class CrafterBridgeBungee extends Plugin {

    private static CrafterBridgeBungee instance;
    private Configuration config;
    private ServerManager serverManager;

    @Override
    public void onEnable() {
        instance = this;
        loadConfig();
        this.serverManager = new ServerManager(this);

        // Listener
        getProxy().getPluginManager().registerListener(this, new ServerSwitchListener(this));
        getProxy().getPluginManager().registerListener(this, new PlayerDisconnectListener(this));
        getProxy().getPluginManager().registerListener(this, new PluginMessageListener(this));
        getProxy().getPluginManager().registerListener(this, new PostLoginListener(this));

        // Commands
        getProxy().getPluginManager().registerCommand(this, new DiscordCommand(this));
        getProxy().getPluginManager().registerCommand(this, new LobbyCommand(this));
        getProxy().getPluginManager().registerCommand(this, new ServerListCommand(this));

        // Plugin Messaging Channel
        getProxy().registerChannel("crafterteam:bridge");
        getProxy().registerChannel("crafterteam:support");
        getProxy().registerChannel("crafterteam:friends");

        getLogger().info("CrafterBridge gestartet!");
    }

    @Override
    public void onDisable() {
        getLogger().info("CrafterBridge gestoppt.");
    }

    private void loadConfig() {
        if (!getDataFolder().exists()) getDataFolder().mkdir();
        File file = new File(getDataFolder(), "config.yml");
        if (!file.exists()) {
            try (InputStream in = getResourceAsStream("config.yml")) {
                Files.copy(in, file.toPath());
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        try {
            config = ConfigurationProvider.getProvider(YamlConfiguration.class).load(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void reloadConfig() {
        File file = new File(getDataFolder(), "config.yml");
        try {
            config = ConfigurationProvider.getProvider(YamlConfiguration.class).load(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public Configuration getConfiguration() {
        return config;
    }

    public ServerManager getServerManager() {
        return serverManager;
    }

    public static CrafterBridgeBungee getInstance() {
        return instance;
    }
}
