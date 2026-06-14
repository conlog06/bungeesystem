package de.crafterteam.crafterbridge.spigot;

import de.crafterteam.crafterbridge.spigot.commands.*;
import de.crafterteam.crafterbridge.spigot.listeners.*;
import org.bukkit.plugin.java.JavaPlugin;

public class CrafterBridgeSpigot extends JavaPlugin {

    private static CrafterBridgeSpigot instance;
    private BridgeMessenger messenger;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.messenger = new BridgeMessenger(this);

        // Register outgoing plugin messaging channel
        getServer().getMessenger().registerOutgoingPluginChannel(this, "crafterteam:bridge");
        getServer().getMessenger().registerIncomingPluginChannel(this, "crafterteam:bridge",
            new BridgeIncomingListener(this));

        // Commands
        getCommand("lobby").setExecutor(new LobbySpigotCommand(this));
        getCommand("hub").setExecutor(new LobbySpigotCommand(this));
        getCommand("server").setExecutor(new ServerSpigotCommand(this));

        getLogger().info("CrafterBridge Spigot gestartet — Server: " + getServerName());

        // Send RESTART_DONE to BungeeCord to unmark this server
        getServer().getScheduler().runTaskLater(this, () -> {
            messenger.sendRestartDone(getServerName());
        }, 40L); // 2 seconds after enable
    }

    @Override
    public void onDisable() {
        // Warn BungeeCord about impending restart
        messenger.sendRestartWarn(getServerName());
        getLogger().info("CrafterBridge Spigot gestoppt — Restart-Signal gesendet.");
    }

    public String getServerName() {
        return getConfig().getString("server-name", getServer().getName());
    }

    public BridgeMessenger getMessenger() {
        return messenger;
    }

    public static CrafterBridgeSpigot getInstance() {
        return instance;
    }
}
