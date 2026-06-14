package de.crafterteam.craftersupport.bungee.listeners;

import de.crafterteam.craftersupport.bungee.CrafterSupportBungee;
import de.crafterteam.craftersupport.shared.SupportReport;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.PluginMessageEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

import java.io.*;
import java.util.Collection;
import java.util.UUID;

public class SupportPluginMessageListener implements Listener {

    private final CrafterSupportBungee plugin;

    public SupportPluginMessageListener(CrafterSupportBungee plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPluginMessage(PluginMessageEvent event) {
        if (!event.getTag().equals("crafterteam:support")) return;

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(event.getData()));
            String action = in.readUTF();

            switch (action) {
                case "OPEN_REPORT_GUI" -> {
                    // Spigot player opened /report → send reasons to Spigot for GUI
                    String playerName = in.readUTF();
                    String targetName = in.readUTF();
                    sendReasonsToSpigot(playerName, targetName);
                }
                case "SUBMIT_REPORT" -> {
                    // Spigot sends completed report form
                    String playerName = in.readUTF();
                    UUID playerUuid = UUID.fromString(in.readUTF());
                    String targetName = in.readUTF();
                    String reason = in.readUTF();
                    String details = in.readUTF();
                    String server = in.readUTF();

                    if (plugin.getReportManager().isOnCooldown(playerUuid)) {
                        long remaining = plugin.getReportManager().getCooldownRemaining(playerUuid);
                        sendMessage(playerName, "§cDu musst noch §e" + remaining + "s §cwarten bevor du erneut reporten kannst.");
                        return;
                    }

                    SupportReport report = plugin.getReportManager().createReport(
                        playerUuid, playerName, targetName, reason, details, server);
                    sendMessage(playerName, "§aReport erfolgreich! &e" + targetName +
                        " §awurde gemeldet. ID: §f" + report.getId());
                }
                case "ADMIN_OPEN_GUI" -> {
                    // Admin opens report overview GUI
                    String adminName = in.readUTF();
                    sendAdminReportList(adminName);
                }
                case "ADMIN_CLAIM" -> {
                    String adminName = in.readUTF();
                    String reportId = in.readUTF();
                    boolean claimed = plugin.getReportManager().claimReport(reportId, adminName);
                    if (claimed) {
                        SupportReport r = plugin.getReportManager().getReport(reportId);
                        sendMessage(adminName, "§aReport §e" + reportId + " §aübernommen. Spieler: §f" + r.getTargetName());
                        // Teleport admin to the reported player's server
                        if (r != null) {
                            teleportAdminToServer(adminName, r.getServer());
                        }
                    } else {
                        sendMessage(adminName, "§cReport nicht gefunden oder bereits bearbeitet.");
                    }
                }
                case "ADMIN_CLOSE" -> {
                    String adminName = in.readUTF();
                    String reportId = in.readUTF();
                    boolean closed = plugin.getReportManager().closeReport(reportId);
                    sendMessage(adminName, closed ? "§aReport §e" + reportId + " §ageschlossen." : "§cReport nicht gefunden.");
                }
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Support plugin message parse error: " + e.getMessage());
        }
    }

    private void sendReasonsToSpigot(String playerName, String targetName) {
        ProxiedPlayer player = ProxyServer.getInstance().getPlayer(playerName);
        if (player == null) return;

        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bos);
            out.writeUTF("SHOW_REASON_GUI");
            out.writeUTF(targetName);
            out.writeInt(plugin.getReportManager().getReasons().size());
            for (String reason : plugin.getReportManager().getReasons()) {
                out.writeUTF(reason);
            }
            player.getServer().sendData("crafterteam:support", bos.toByteArray());
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void sendAdminReportList(String adminName) {
        ProxiedPlayer admin = ProxyServer.getInstance().getPlayer(adminName);
        if (admin == null) return;

        Collection<SupportReport> openReports = plugin.getReportManager().getOpenReports();
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bos);
            out.writeUTF("SHOW_ADMIN_GUI");
            out.writeInt(openReports.size());
            for (SupportReport r : openReports) {
                out.writeUTF(r.getId());
                out.writeUTF(r.getReporterName());
                out.writeUTF(r.getTargetName());
                out.writeUTF(r.getReason());
                out.writeUTF(r.getServer());
                out.writeUTF(r.getFormattedTime());
                out.writeUTF(r.getStatus().name());
                out.writeUTF(r.getClaimedByName() != null ? r.getClaimedByName() : "");
            }
            admin.getServer().sendData("crafterteam:support", bos.toByteArray());
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void teleportAdminToServer(String adminName, String server) {
        ProxiedPlayer admin = ProxyServer.getInstance().getPlayer(adminName);
        if (admin == null) return;
        net.md_5.bungee.api.config.ServerInfo target =
            ProxyServer.getInstance().getServerInfo(server);
        if (target != null) admin.connect(target);
    }

    private void sendMessage(String playerName, String msg) {
        ProxiedPlayer player = ProxyServer.getInstance().getPlayer(playerName);
        if (player != null) {
            player.sendMessage(new net.md_5.bungee.api.chat.TextComponent(
                net.md_5.bungee.api.ChatColor.translateAlternateColorCodes('&', msg)));
        }
    }
}
