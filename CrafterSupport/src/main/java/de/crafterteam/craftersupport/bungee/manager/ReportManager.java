package de.crafterteam.craftersupport.bungee.manager;

import de.crafterteam.craftersupport.bungee.CrafterSupportBungee;
import de.crafterteam.craftersupport.shared.SupportReport;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class ReportManager {

    private final CrafterSupportBungee plugin;
    private final Map<String, SupportReport> reports = new ConcurrentHashMap<>();
    private final AtomicInteger idCounter = new AtomicInteger(1000);
    // Cooldown: player uuid → last report time
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public ReportManager(CrafterSupportBungee plugin) {
        this.plugin = plugin;
    }

    public boolean isOnCooldown(UUID uuid) {
        long cooldownMs = plugin.getConfiguration().getLong("report-cooldown-seconds", 60) * 1000L;
        Long last = cooldowns.get(uuid);
        if (last == null) return false;
        return System.currentTimeMillis() - last < cooldownMs;
    }

    public long getCooldownRemaining(UUID uuid) {
        long cooldownMs = plugin.getConfiguration().getLong("report-cooldown-seconds", 60) * 1000L;
        Long last = cooldowns.get(uuid);
        if (last == null) return 0;
        long remaining = cooldownMs - (System.currentTimeMillis() - last);
        return Math.max(0, remaining / 1000);
    }

    public SupportReport createReport(UUID reporterUuid, String reporterName,
                                      String targetName, String reason,
                                      String details, String server) {
        String id = "R-" + idCounter.getAndIncrement();
        SupportReport report = new SupportReport(id, reporterUuid, reporterName,
            targetName, reason, details, server);
        reports.put(id, report);
        cooldowns.put(reporterUuid, System.currentTimeMillis());

        notifyAdmins(report);
        return report;
    }

    private void notifyAdmins(SupportReport report) {
        String permission = plugin.getConfiguration().getString("admin-permission", "crafterteam.support.admin");
        String msg = ChatColor.translateAlternateColorCodes('&',
            "&8[&cSupport&8] &7Neues Report: &e" + report.getReporterName() +
            " &7meldet &c" + report.getTargetName() +
            " &8| &7Grund: &f" + report.getReason() +
            " &8| &7Server: &b" + report.getServer() +
            " &8| &7ID: &a" + report.getId());

        for (ProxiedPlayer p : ProxyServer.getInstance().getPlayers()) {
            if (p.hasPermission(permission)) {
                p.sendMessage(new TextComponent(msg));
            }
        }
    }

    public boolean claimReport(String reportId, String adminName) {
        SupportReport report = reports.get(reportId);
        if (report == null) return false;
        if (report.getStatus() != SupportReport.Status.OPEN) return false;
        report.setStatus(SupportReport.Status.IN_PROGRESS);
        report.setClaimedByName(adminName);
        return true;
    }

    public boolean closeReport(String reportId) {
        SupportReport report = reports.get(reportId);
        if (report == null) return false;
        report.setStatus(SupportReport.Status.CLOSED);
        reports.remove(reportId);
        return true;
    }

    public SupportReport getReport(String id) {
        return reports.get(id);
    }

    public Collection<SupportReport> getOpenReports() {
        List<SupportReport> open = new ArrayList<>();
        for (SupportReport r : reports.values()) {
            if (r.getStatus() != SupportReport.Status.CLOSED) open.add(r);
        }
        open.sort(Comparator.comparingLong(SupportReport::getTimestamp));
        return open;
    }

    public List<String> getReasons() {
        return plugin.getConfiguration().getStringList("report-reasons");
    }
}
