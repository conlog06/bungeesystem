package de.crafterteam.craftersocial.bungee.manager;

import de.crafterteam.craftersocial.bungee.CrafterSocialBungee;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class FriendManager {

    private final CrafterSocialBungee plugin;

    public FriendManager(CrafterSocialBungee plugin) {
        this.plugin = plugin;
    }

    private Connection db() { return plugin.getDatabaseManager().getConnection(); }

    // "INSERT OR IGNORE" (SQLite) vs "INSERT IGNORE" (MySQL)
    private String insertIgnore(String table, String cols, String vals) {
        if (plugin.getDatabaseManager().isMysql()) {
            return "INSERT IGNORE INTO " + table + " (" + cols + ") VALUES(" + vals + ")";
        }
        return "INSERT OR IGNORE INTO " + table + " (" + cols + ") VALUES(" + vals + ")";
    }

    public CompletableFuture<Boolean> sendRequest(String fromUuid, String toUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                if (areFriends(fromUuid, toUuid)) return false;
                PreparedStatement check = db().prepareStatement(
                    "SELECT 1 FROM friend_requests WHERE from_uuid=? AND to_uuid=?");
                check.setString(1, fromUuid); check.setString(2, toUuid);
                if (check.executeQuery().next()) { check.close(); return false; }
                check.close();

                PreparedStatement ps = db().prepareStatement(
                    insertIgnore("friend_requests", "from_uuid,to_uuid,sent_at", "?,?,?"));
                ps.setString(1, fromUuid); ps.setString(2, toUuid);
                ps.setLong(3, System.currentTimeMillis());
                boolean ok = ps.executeUpdate() > 0;
                ps.close();
                return ok;
            } catch (SQLException e) { e.printStackTrace(); return false; }
        });
    }

    public CompletableFuture<Boolean> acceptRequest(String fromUuid, String toUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                PreparedStatement check = db().prepareStatement(
                    "SELECT 1 FROM friend_requests WHERE from_uuid=? AND to_uuid=?");
                check.setString(1, fromUuid); check.setString(2, toUuid);
                boolean exists = check.executeQuery().next();
                check.close();
                if (!exists) return false;

                PreparedStatement del = db().prepareStatement(
                    "DELETE FROM friend_requests WHERE from_uuid=? AND to_uuid=?");
                del.setString(1, fromUuid); del.setString(2, toUuid);
                del.executeUpdate(); del.close();

                long now = System.currentTimeMillis();
                String sql = insertIgnore("friends", "player_uuid,friend_uuid,created_at", "?,?,?");
                PreparedStatement ins = db().prepareStatement(sql);
                ins.setString(1, fromUuid); ins.setString(2, toUuid); ins.setLong(3, now);
                ins.executeUpdate();
                ins.setString(1, toUuid); ins.setString(2, fromUuid); ins.setLong(3, now);
                ins.executeUpdate();
                ins.close();
                return true;
            } catch (SQLException e) { e.printStackTrace(); return false; }
        });
    }

    public CompletableFuture<Boolean> denyRequest(String fromUuid, String toUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                PreparedStatement ps = db().prepareStatement(
                    "DELETE FROM friend_requests WHERE from_uuid=? AND to_uuid=?");
                ps.setString(1, fromUuid); ps.setString(2, toUuid);
                boolean ok = ps.executeUpdate() > 0;
                ps.close();
                return ok;
            } catch (SQLException e) { e.printStackTrace(); return false; }
        });
    }

    public CompletableFuture<Boolean> removeFriend(String playerUuid, String friendUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                PreparedStatement ps = db().prepareStatement(
                    "DELETE FROM friends WHERE (player_uuid=? AND friend_uuid=?) OR (player_uuid=? AND friend_uuid=?)");
                ps.setString(1, playerUuid); ps.setString(2, friendUuid);
                ps.setString(3, friendUuid); ps.setString(4, playerUuid);
                boolean ok = ps.executeUpdate() > 0;
                ps.close();
                return ok;
            } catch (SQLException e) { e.printStackTrace(); return false; }
        });
    }

    public boolean areFriends(String uuid1, String uuid2) {
        try {
            PreparedStatement ps = db().prepareStatement(
                "SELECT 1 FROM friends WHERE player_uuid=? AND friend_uuid=?");
            ps.setString(1, uuid1); ps.setString(2, uuid2);
            boolean result = ps.executeQuery().next();
            ps.close();
            return result;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public CompletableFuture<List<String>> getFriends(String playerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<String> friends = new ArrayList<>();
            try {
                PreparedStatement ps = db().prepareStatement(
                    "SELECT friend_uuid FROM friends WHERE player_uuid=?");
                ps.setString(1, playerUuid);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) friends.add(rs.getString("friend_uuid"));
                ps.close();
            } catch (SQLException e) { e.printStackTrace(); }
            return friends;
        });
    }

    public CompletableFuture<List<String>> getPendingRequests(String toUuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<String> requests = new ArrayList<>();
            try {
                PreparedStatement ps = db().prepareStatement(
                    "SELECT from_uuid FROM friend_requests WHERE to_uuid=?");
                ps.setString(1, toUuid);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) requests.add(rs.getString("from_uuid"));
                ps.close();
            } catch (SQLException e) { e.printStackTrace(); }
            return requests;
        });
    }

    public int getFriendCount(String playerUuid) {
        try {
            PreparedStatement ps = db().prepareStatement(
                "SELECT COUNT(*) FROM friends WHERE player_uuid=?");
            ps.setString(1, playerUuid);
            ResultSet rs = ps.executeQuery();
            int count = rs.next() ? rs.getInt(1) : 0;
            ps.close();
            return count;
        } catch (SQLException e) { e.printStackTrace(); return 0; }
    }

    public boolean isOnline(String uuid) {
        try {
            return ProxyServer.getInstance().getPlayer(UUID.fromString(uuid)) != null;
        } catch (IllegalArgumentException e) { return false; }
    }

    public String getServer(String uuid) {
        try {
            ProxiedPlayer p = ProxyServer.getInstance().getPlayer(UUID.fromString(uuid));
            if (p == null || p.getServer() == null) return null;
            return p.getServer().getInfo().getName();
        } catch (IllegalArgumentException e) { return null; }
    }
}
