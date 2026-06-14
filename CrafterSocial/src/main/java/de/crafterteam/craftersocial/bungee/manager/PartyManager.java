package de.crafterteam.craftersocial.bungee.manager;

import de.crafterteam.craftersocial.bungee.CrafterSocialBungee;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class PartyManager {

    private final CrafterSocialBungee plugin;

    // partyId → Party
    private final Map<String, Party> parties = new ConcurrentHashMap<>();
    // playerUuid → partyId
    private final Map<String, String> playerParty = new ConcurrentHashMap<>();
    // pending invites: invitee uuid → inviter uuid + partyId
    private final Map<String, PartyInvite> pendingInvites = new ConcurrentHashMap<>();

    public record PartyInvite(String partyId, String inviterUuid, long sentAt) {}

    public static class Party {
        private final String id;
        private String leaderUuid;
        private final Set<String> members = new LinkedHashSet<>();
        private boolean open = false; // any friend can join

        public Party(String id, String leaderUuid) {
            this.id = id;
            this.leaderUuid = leaderUuid;
            this.members.add(leaderUuid);
        }

        public String getId() { return id; }
        public String getLeaderUuid() { return leaderUuid; }
        public void setLeaderUuid(String uuid) { this.leaderUuid = uuid; }
        public Set<String> getMembers() { return members; }
        public boolean isOpen() { return open; }
        public void setOpen(boolean o) { this.open = o; }
        public boolean isLeader(String uuid) { return leaderUuid.equals(uuid); }
        public int size() { return members.size(); }
    }

    public PartyManager(CrafterSocialBungee plugin) {
        this.plugin = plugin;
    }

    // ── Create / Disband ──────────────────────────────────────────────────────

    public Party createParty(String leaderUuid) {
        if (playerParty.containsKey(leaderUuid)) return null; // already in party
        String id = UUID.randomUUID().toString();
        Party party = new Party(id, leaderUuid);
        parties.put(id, party);
        playerParty.put(leaderUuid, id);
        return party;
    }

    public boolean disbandParty(String partyId) {
        Party party = parties.get(partyId);
        if (party == null) return false;
        for (String member : new ArrayList<>(party.getMembers())) {
            playerParty.remove(member);
            sendMessage(member, "§cDie Party wurde aufgelöst.");
        }
        parties.remove(partyId);
        return true;
    }

    // ── Invites ───────────────────────────────────────────────────────────────

    public boolean invite(String inviterUuid, String targetUuid) {
        String partyId = playerParty.get(inviterUuid);
        if (partyId == null) {
            // Auto-create party
            Party p = createParty(inviterUuid);
            if (p == null) return false;
            partyId = p.getId();
        }
        Party party = parties.get(partyId);
        if (!party.isLeader(inviterUuid)) return false;
        if (party.size() >= plugin.getConfiguration().getInt("party.max-size", 16)) return false;
        if (playerParty.containsKey(targetUuid)) return false;

        pendingInvites.put(targetUuid, new PartyInvite(partyId, inviterUuid,
            System.currentTimeMillis()));

        // Auto-expire invite after 60s
        ProxyServer.getInstance().getScheduler().schedule(plugin, () ->
            pendingInvites.remove(targetUuid), 60, java.util.concurrent.TimeUnit.SECONDS);

        return true;
    }

    public boolean acceptInvite(String playerUuid, String playerName) {
        PartyInvite invite = pendingInvites.remove(playerUuid);
        if (invite == null) return false;
        if (System.currentTimeMillis() - invite.sentAt() > 60000) return false;

        Party party = parties.get(invite.partyId());
        if (party == null) return false;

        party.getMembers().add(playerUuid);
        playerParty.put(playerUuid, invite.partyId());

        broadcastToParty(invite.partyId(),
            "§a" + playerName + " §7ist der Party beigetreten!");
        return true;
    }

    public boolean denyInvite(String playerUuid) {
        return pendingInvites.remove(playerUuid) != null;
    }

    // ── Leave / Kick ──────────────────────────────────────────────────────────

    public boolean leaveParty(String playerUuid, String playerName) {
        String partyId = playerParty.remove(playerUuid);
        if (partyId == null) return false;

        Party party = parties.get(partyId);
        if (party == null) return false;

        party.getMembers().remove(playerUuid);
        sendMessage(playerUuid, "§cDu hast die Party verlassen.");

        if (party.size() == 0) {
            parties.remove(partyId);
        } else if (party.isLeader(playerUuid)) {
            // Transfer leadership to next member
            String newLeader = party.getMembers().iterator().next();
            party.setLeaderUuid(newLeader);
            broadcastToParty(partyId,
                "§e" + plugin.getDatabaseManager().getNameByUuid(newLeader) +
                " §7ist jetzt der Party-Leader.");
        } else {
            broadcastToParty(partyId, "§c" + playerName + " §7hat die Party verlassen.");
        }
        return true;
    }

    public boolean kickFromParty(String leaderUuid, String targetUuid) {
        String partyId = playerParty.get(leaderUuid);
        if (partyId == null) return false;
        Party party = parties.get(partyId);
        if (!party.isLeader(leaderUuid)) return false;
        if (!party.getMembers().contains(targetUuid)) return false;

        party.getMembers().remove(targetUuid);
        playerParty.remove(targetUuid);
        sendMessage(targetUuid, "§cDu wurdest aus der Party gekickt.");
        String targetName = plugin.getDatabaseManager().getNameByUuid(targetUuid);
        broadcastToParty(partyId, "§c" + targetName + " §7wurde aus der Party gekickt.");
        return true;
    }

    public boolean transferLeader(String currentLeaderUuid, String newLeaderUuid) {
        String partyId = playerParty.get(currentLeaderUuid);
        if (partyId == null) return false;
        Party party = parties.get(partyId);
        if (!party.isLeader(currentLeaderUuid)) return false;
        if (!party.getMembers().contains(newLeaderUuid)) return false;
        party.setLeaderUuid(newLeaderUuid);
        String newName = plugin.getDatabaseManager().getNameByUuid(newLeaderUuid);
        broadcastToParty(partyId, "§e" + newName + " §7ist jetzt der Party-Leader.");
        return true;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    public Party getParty(String playerUuid) {
        String partyId = playerParty.get(playerUuid);
        return partyId != null ? parties.get(partyId) : null;
    }

    public boolean isInParty(String uuid) { return playerParty.containsKey(uuid); }
    public boolean hasPendingInvite(String uuid) { return pendingInvites.containsKey(uuid); }

    public void broadcastToParty(String partyId, String message) {
        Party party = parties.get(partyId);
        if (party == null) return;
        for (String uuid : party.getMembers()) {
            sendMessage(uuid, message);
        }
    }

    public void sendPartyChat(String senderUuid, String senderName, String message) {
        String partyId = playerParty.get(senderUuid);
        if (partyId == null) return;
        broadcastToParty(partyId, "§9[Party] §f" + senderName + "§8: §7" + message);
    }

    private void sendMessage(String uuid, String message) {
        ProxiedPlayer p = ProxyServer.getInstance().getPlayer(java.util.UUID.fromString(uuid));
        if (p != null) p.sendMessage(new TextComponent(
            net.md_5.bungee.api.ChatColor.translateAlternateColorCodes('&', message)));
    }
}
