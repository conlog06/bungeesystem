package de.crafterteam.craftersupport.spigot.listeners;

import de.crafterteam.craftersupport.spigot.CrafterSupportSpigot;
import de.crafterteam.craftersupport.spigot.gui.SupportGuiManager;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class SupportIncomingListener implements PluginMessageListener {

    private final CrafterSupportSpigot plugin;
    private final SupportGuiManager guiManager;

    public SupportIncomingListener(CrafterSupportSpigot plugin) {
        this.plugin = plugin;
        this.guiManager = plugin.getGuiManager();
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!channel.equals("crafterteam:support")) return;

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(message));
            String action = in.readUTF();

            switch (action) {
                case "OPEN_REPORT_GUI_FOR" -> {
                    String playerName = in.readUTF();
                    String targetName = in.readUTF();
                    Player reporter = plugin.getServer().getPlayer(playerName);
                    if (reporter != null) {
                        // Request reasons from BungeeCord
                        plugin.getSupportMessenger().openReportGui(reporter, targetName);
                    }
                }
                case "SHOW_REASON_GUI" -> {
                    String targetName = in.readUTF();
                    int count = in.readInt();
                    List<String> reasons = new ArrayList<>();
                    for (int i = 0; i < count; i++) reasons.add(in.readUTF());

                    // Open on main thread
                    plugin.getServer().getScheduler().runTask(plugin, () ->
                        guiManager.openReasonGUI(player, targetName, reasons));
                }
                case "SHOW_ADMIN_GUI" -> {
                    int count = in.readInt();
                    List<SupportGuiManager.AdminReportEntry> reports = new ArrayList<>();
                    for (int i = 0; i < count; i++) {
                        reports.add(new SupportGuiManager.AdminReportEntry(
                            in.readUTF(), in.readUTF(), in.readUTF(),
                            in.readUTF(), in.readUTF(), in.readUTF(),
                            in.readUTF(), in.readUTF()
                        ));
                    }
                    plugin.getServer().getScheduler().runTask(plugin, () ->
                        guiManager.openAdminGUI(player, reports));
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
