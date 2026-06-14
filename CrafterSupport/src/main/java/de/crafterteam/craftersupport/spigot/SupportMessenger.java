package de.crafterteam.craftersupport.spigot;

import org.bukkit.entity.Player;

import java.io.*;

public class SupportMessenger {

    private final CrafterSupportSpigot plugin;

    public SupportMessenger(CrafterSupportSpigot plugin) {
        this.plugin = plugin;
    }

    public void openReportGui(Player player, String targetName) {
        send(player, out -> {
            out.writeUTF("OPEN_REPORT_GUI");
            out.writeUTF(player.getName());
            out.writeUTF(targetName);
        });
    }

    public void submitReport(Player player, String targetName, String reason, String details) {
        String serverName = plugin.getConfig().getString("server-name",
            plugin.getServer().getName());
        send(player, out -> {
            out.writeUTF("SUBMIT_REPORT");
            out.writeUTF(player.getName());
            out.writeUTF(player.getUniqueId().toString());
            out.writeUTF(targetName);
            out.writeUTF(reason);
            out.writeUTF(details);
            out.writeUTF(serverName);
        });
    }

    public void requestAdminGui(Player admin) {
        send(admin, out -> {
            out.writeUTF("ADMIN_OPEN_GUI");
            out.writeUTF(admin.getName());
        });
    }

    public void claimReport(Player admin, String reportId) {
        send(admin, out -> {
            out.writeUTF("ADMIN_CLAIM");
            out.writeUTF(admin.getName());
            out.writeUTF(reportId);
        });
    }

    public void closeReport(Player admin, String reportId) {
        send(admin, out -> {
            out.writeUTF("ADMIN_CLOSE");
            out.writeUTF(admin.getName());
            out.writeUTF(reportId);
        });
    }

    @FunctionalInterface
    interface DataWriter {
        void write(DataOutputStream out) throws IOException;
    }

    private void send(Player player, DataWriter writer) {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bos);
            writer.write(out);
            player.sendPluginMessage(plugin, "crafterteam:support", bos.toByteArray());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
