package de.crafterteam.crafterclientguard.bungee.manager;

import java.util.*;

public class ClientData {

    public enum ClientType {
        VANILLA, LABYMOD, BADLION, LUNAR, FEATHER, NORISK, FORGE, FABRIC, UNKNOWN
    }

    private final UUID uuid;
    private final String playerName;
    private ClientType clientType = ClientType.UNKNOWN;
    private String clientVersion = "";
    private final List<String> detectedMods = new ArrayList<>();
    private final List<String> blockedMods = new ArrayList<>();
    private boolean hasIllegalMods = false;

    public ClientData(UUID uuid, String playerName) {
        this.uuid = uuid;
        this.playerName = playerName;
    }

    public UUID getUuid() { return uuid; }
    public String getPlayerName() { return playerName; }
    public ClientType getClientType() { return clientType; }
    public void setClientType(ClientType type) { this.clientType = type; }
    public String getClientVersion() { return clientVersion; }
    public void setClientVersion(String v) { this.clientVersion = v; }
    public List<String> getDetectedMods() { return detectedMods; }
    public List<String> getBlockedMods() { return blockedMods; }
    public boolean hasIllegalMods() { return hasIllegalMods; }
    public void setHasIllegalMods(boolean b) { this.hasIllegalMods = b; }

    public void addMod(String mod) { detectedMods.add(mod); }
    public void addBlockedMod(String mod) {
        blockedMods.add(mod);
        hasIllegalMods = true;
    }

    public String getSummary() {
        return "Client: " + clientType.name() + " " + clientVersion +
            " | Mods: " + detectedMods.size() +
            (hasIllegalMods ? " | §cVerbotene Mods: " + blockedMods.size() : "");
    }
}
