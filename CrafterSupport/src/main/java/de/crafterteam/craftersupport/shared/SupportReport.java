package de.crafterteam.craftersupport.shared;

import java.util.UUID;

public class SupportReport {

    public enum Status {
        OPEN, IN_PROGRESS, CLOSED
    }

    private final String id;
    private final UUID reporterUuid;
    private final String reporterName;
    private final String targetName;
    private final String reason;
    private final String details;
    private final String server;
    private final long timestamp;
    private Status status;
    private String claimedByName; // Admin who claimed it

    public SupportReport(String id, UUID reporterUuid, String reporterName,
                         String targetName, String reason, String details,
                         String server) {
        this.id = id;
        this.reporterUuid = reporterUuid;
        this.reporterName = reporterName;
        this.targetName = targetName;
        this.reason = reason;
        this.details = details;
        this.server = server;
        this.timestamp = System.currentTimeMillis();
        this.status = Status.OPEN;
    }

    public String getId() { return id; }
    public UUID getReporterUuid() { return reporterUuid; }
    public String getReporterName() { return reporterName; }
    public String getTargetName() { return targetName; }
    public String getReason() { return reason; }
    public String getDetails() { return details; }
    public String getServer() { return server; }
    public long getTimestamp() { return timestamp; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getClaimedByName() { return claimedByName; }
    public void setClaimedByName(String name) { this.claimedByName = name; }

    public String getFormattedTime() {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd.MM HH:mm");
        return sdf.format(new java.util.Date(timestamp));
    }
}
