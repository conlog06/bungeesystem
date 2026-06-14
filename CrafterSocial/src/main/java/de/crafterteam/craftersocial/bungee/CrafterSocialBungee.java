package de.crafterteam.craftersocial.bungee;

import de.crafterteam.craftersocial.bungee.commands.*;
import de.crafterteam.craftersocial.bungee.listeners.*;
import de.crafterteam.craftersocial.bungee.manager.*;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.config.Configuration;
import net.md_5.bungee.config.ConfigurationProvider;
import net.md_5.bungee.config.YamlConfiguration;

import java.io.*;
import java.nio.file.Files;

public class CrafterSocialBungee extends Plugin {

    private static CrafterSocialBungee instance;
    private Configuration config;
    private DatabaseManager databaseManager;
    private FriendManager friendManager;
    private ClanManager clanManager;
    private PartyManager partyManager;

    @Override
    public void onEnable() {
        instance = this;
        loadConfig();

        this.databaseManager = new DatabaseManager(this);
        this.friendManager   = new FriendManager(this);
        this.clanManager     = new ClanManager(this);
        this.partyManager    = new PartyManager(this);

        // Listeners
        getProxy().getPluginManager().registerListener(this, new SocialPluginMessageListener(this));
        getProxy().getPluginManager().registerListener(this, new PlayerConnectionListener(this));

        // Commands
        getProxy().getPluginManager().registerCommand(this, new FriendCommand(this));
        getProxy().getPluginManager().registerCommand(this, new ClanCommand(this));
        getProxy().getPluginManager().registerCommand(this, new PartyCommand(this));
        getProxy().getPluginManager().registerCommand(this, new MsgCommand(this));

        getProxy().registerChannel("crafterteam:social");

        getLogger().info("CrafterSocial gestartet!");
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) databaseManager.close();
    }

    private void loadConfig() {
        if (!getDataFolder().exists()) getDataFolder().mkdir();
        File file = new File(getDataFolder(), "config.yml");
        if (!file.exists()) {
            try (InputStream in = getResourceAsStream("social-config.yml")) {
                Files.copy(in, file.toPath());
            } catch (IOException e) { e.printStackTrace(); }
        }
        try {
            config = ConfigurationProvider.getProvider(YamlConfiguration.class).load(file);
        } catch (IOException e) { e.printStackTrace(); }
    }

    public Configuration getConfiguration() { return config; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public FriendManager getFriendManager() { return friendManager; }
    public ClanManager getClanManager() { return clanManager; }
    public PartyManager getPartyManager() { return partyManager; }
    public static CrafterSocialBungee getInstance() { return instance; }
}
