package de.crafterteam.craftersocial.bungee.manager;

import de.crafterteam.craftersocial.bungee.CrafterSocialBungee;

import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class ClanManager {

    private final CrafterSocialBungee plugin;

    public enum ClanRole {
        OWNER(4), CO_OWNER(3), ELDER(2), MEMBER(1);
        private final int level;
        ClanRole(int l) { this.level = l; }
        public int getLevel() { return level; }
        public boolean isAtLeast(ClanRole other) { return level >= other.level; }
    }

    public record ClanInfo(String id, String name, String tag, String ownerUuid,
                           long createdAt, long bankBalance, String description) {}

    public record ClanMember(String uuid, String name, ClanRole role, long joinedAt) {}

    public ClanManager(CrafterSocialBungee plugin) {
        this.plugin = plugin;
    }

    private Connection db() { return plugin.getDatabaseManager().getConnection(); }

    private String ins(String table, String cols, String vals) {
        if (plugin.getDatabaseManager().isMysql())
            return "INSERT IGNORE INTO " + table + " (" + cols + ") VALUES(" + vals + ")";
        return "INSERT OR IGNORE INTO " + table + " (" + cols + ") VALUES(" + vals + ")";
    }

    public CompletableFuture<String> createClan(String ownerUuid, String ownerName,
                                                 String name, String tag) {
        return CompletableFuture.supplyAsync(() -> {
            if (name.length() < 3 || name.length() > 32) return "NAME_LENGTH";
            if (tag.length() < 2 || tag.length() > 6)   return "TAG_LENGTH";
            if (!name.matches("[a-zA-Z0-9_]+"))           return "NAME_INVALID";
            if (!tag.matches("[a-zA-Z0-9]+"))             return "TAG_INVALID";
            try {
                PreparedStatement chk = db().prepareStatement(
                    "SELECT 1 FROM clans WHERE LOWER(name)=LOWER(?) OR LOWER(tag)=LOWER(?)");
                chk.setString(1, name); chk.setString(2, tag);
                boolean exists = chk.executeQuery().next();
                chk.close();
                if (exists) return "ALREADY_EXISTS";
                if (getClanIdByMember(ownerUuid) != null) return "ALREADY_IN_CLAN";

                String id = UUID.randomUUID().toString();
                PreparedStatement ps = db().prepareStatement(
                    "INSERT INTO clans (id,name,tag,owner_uuid,created_at,bank_balance) VALUES(?,?,?,?,?,0)");
                ps.setString(1, id); ps.setString(2, name); ps.setString(3, tag);
                ps.setString(4, ownerUuid); ps.setLong(5, System.currentTimeMillis());
                ps.executeUpdate(); ps.close();
                addMember(id, ownerUuid, ownerName, ClanRole.OWNER);
                return "SUCCESS:" + id;
            } catch (SQLException e) { e.printStackTrace(); return "ERROR"; }
        });
    }

    public String getClanIdByMember(String playerUuid) {
        try {
            PreparedStatement ps = db().prepareStatement(
                "SELECT clan_id FROM clan_members WHERE player_uuid=?");
            ps.setString(1, playerUuid);
            ResultSet rs = ps.executeQuery();
            String result = rs.next() ? rs.getString("clan_id") : null;
            ps.close();
            return result;
        } catch (SQLException e) { e.printStackTrace(); return null; }
    }

    public ClanInfo getClanInfo(String clanId) {
        try {
            PreparedStatement ps = db().prepareStatement("SELECT * FROM clans WHERE id=?");
            ps.setString(1, clanId);
            ResultSet rs = ps.executeQuery();
            ClanInfo result = null;
            if (rs.next()) result = new ClanInfo(rs.getString("id"), rs.getString("name"),
                rs.getString("tag"), rs.getString("owner_uuid"), rs.getLong("created_at"),
                rs.getLong("bank_balance"), rs.getString("description"));
            ps.close();
            return result;
        } catch (SQLException e) { e.printStackTrace(); return null; }
    }

    public ClanInfo getClanByTag(String tag) {
        try {
            PreparedStatement ps = db().prepareStatement(
                "SELECT * FROM clans WHERE LOWER(tag)=LOWER(?)");
            ps.setString(1, tag);
            ResultSet rs = ps.executeQuery();
            ClanInfo result = null;
            if (rs.next()) result = new ClanInfo(rs.getString("id"), rs.getString("name"),
                rs.getString("tag"), rs.getString("owner_uuid"), rs.getLong("created_at"),
                rs.getLong("bank_balance"), rs.getString("description"));
            ps.close();
            return result;
        } catch (SQLException e) { e.printStackTrace(); return null; }
    }

    public void addMember(String clanId, String uuid, String name, ClanRole role) {
        try {
            PreparedStatement ps = db().prepareStatement(
                ins("clan_members", "clan_id,player_uuid,player_name,role,joined_at", "?,?,?,?,?"));
            ps.setString(1, clanId); ps.setString(2, uuid); ps.setString(3, name);
            ps.setString(4, role.name()); ps.setLong(5, System.currentTimeMillis());
            ps.executeUpdate(); ps.close();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public boolean removeMember(String clanId, String uuid) {
        try {
            PreparedStatement ps = db().prepareStatement(
                "DELETE FROM clan_members WHERE clan_id=? AND player_uuid=?");
            ps.setString(1, clanId); ps.setString(2, uuid);
            boolean ok = ps.executeUpdate() > 0;
            ps.close();
            return ok;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public List<ClanMember> getMembers(String clanId) {
        List<ClanMember> members = new ArrayList<>();
        try {
            PreparedStatement ps = db().prepareStatement(
                "SELECT * FROM clan_members WHERE clan_id=? ORDER BY joined_at ASC");
            ps.setString(1, clanId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) members.add(new ClanMember(
                rs.getString("player_uuid"), rs.getString("player_name"),
                ClanRole.valueOf(rs.getString("role")), rs.getLong("joined_at")));
            ps.close();
        } catch (SQLException e) { e.printStackTrace(); }
        return members;
    }

    public ClanRole getMemberRole(String clanId, String uuid) {
        try {
            PreparedStatement ps = db().prepareStatement(
                "SELECT role FROM clan_members WHERE clan_id=? AND player_uuid=?");
            ps.setString(1, clanId); ps.setString(2, uuid);
            ResultSet rs = ps.executeQuery();
            ClanRole role = rs.next() ? ClanRole.valueOf(rs.getString("role")) : null;
            ps.close();
            return role;
        } catch (SQLException e) { e.printStackTrace(); return null; }
    }

    public boolean setRole(String clanId, String uuid, ClanRole role) {
        try {
            PreparedStatement ps = db().prepareStatement(
                "UPDATE clan_members SET role=? WHERE clan_id=? AND player_uuid=?");
            ps.setString(1, role.name()); ps.setString(2, clanId); ps.setString(3, uuid);
            boolean ok = ps.executeUpdate() > 0;
            ps.close();
            return ok;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public long getBankBalance(String clanId) {
        ClanInfo info = getClanInfo(clanId);
        return info != null ? info.bankBalance() : 0;
    }

    public boolean depositToBank(String clanId, long amount) {
        try {
            PreparedStatement ps = db().prepareStatement(
                "UPDATE clans SET bank_balance=bank_balance+? WHERE id=?");
            ps.setLong(1, amount); ps.setString(2, clanId);
            boolean ok = ps.executeUpdate() > 0;
            ps.close();
            return ok;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean withdrawFromBank(String clanId, long amount) {
        if (getBankBalance(clanId) < amount) return false;
        try {
            PreparedStatement ps = db().prepareStatement(
                "UPDATE clans SET bank_balance=bank_balance-? WHERE id=? AND bank_balance>=?");
            ps.setLong(1, amount); ps.setString(2, clanId); ps.setLong(3, amount);
            boolean ok = ps.executeUpdate() > 0;
            ps.close();
            return ok;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean sendInvite(String clanId, String targetUuid, String inviterUuid) {
        try {
            PreparedStatement ps = db().prepareStatement(
                ins("clan_invites", "clan_id,player_uuid,invited_by,sent_at", "?,?,?,?"));
            ps.setString(1, clanId); ps.setString(2, targetUuid);
            ps.setString(3, inviterUuid); ps.setLong(4, System.currentTimeMillis());
            boolean ok = ps.executeUpdate() > 0;
            ps.close();
            return ok;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean hasPendingInvite(String clanId, String uuid) {
        try {
            PreparedStatement ps = db().prepareStatement(
                "SELECT 1 FROM clan_invites WHERE clan_id=? AND player_uuid=?");
            ps.setString(1, clanId); ps.setString(2, uuid);
            boolean result = ps.executeQuery().next();
            ps.close();
            return result;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean acceptInvite(String clanId, String uuid, String name) {
        if (!hasPendingInvite(clanId, uuid)) return false;
        try {
            PreparedStatement del = db().prepareStatement(
                "DELETE FROM clan_invites WHERE clan_id=? AND player_uuid=?");
            del.setString(1, clanId); del.setString(2, uuid);
            del.executeUpdate(); del.close();
        } catch (SQLException e) { e.printStackTrace(); }
        addMember(clanId, uuid, name, ClanRole.MEMBER);
        return true;
    }

    public boolean deleteClan(String clanId) {
        try {
            PreparedStatement m = db().prepareStatement(
                "DELETE FROM clan_members WHERE clan_id=?");
            m.setString(1, clanId); m.executeUpdate(); m.close();
            PreparedStatement i = db().prepareStatement(
                "DELETE FROM clan_invites WHERE clan_id=?");
            i.setString(1, clanId); i.executeUpdate(); i.close();
            PreparedStatement c = db().prepareStatement("DELETE FROM clans WHERE id=?");
            c.setString(1, clanId); c.executeUpdate(); c.close();
            return true;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public void setDescription(String clanId, String desc) {
        try {
            PreparedStatement ps = db().prepareStatement(
                "UPDATE clans SET description=? WHERE id=?");
            ps.setString(1, desc); ps.setString(2, clanId);
            ps.executeUpdate(); ps.close();
        } catch (SQLException e) { e.printStackTrace(); }
    }
}
