package de.crafterteam.craftersocial.bungee.manager;

import de.crafterteam.craftersocial.bungee.CrafterSocialBungee;

import java.io.File;
import java.sql.*;
import java.util.logging.Level;

public class DatabaseManager {

    private final CrafterSocialBungee plugin;
    private Connection connection;
    private final boolean mysql;

    public DatabaseManager(CrafterSocialBungee plugin) {
        this.plugin = plugin;
        this.mysql = plugin.getConfiguration().getBoolean("database.mysql", false);
        connect();
        createTables();
    }

    private void connect() {
        try {
            if (mysql) {
                String host = plugin.getConfiguration().getString("database.host", "localhost");
                int port    = plugin.getConfiguration().getInt("database.port", 3306);
                String db   = plugin.getConfiguration().getString("database.database", "crafterteam");
                String user = plugin.getConfiguration().getString("database.username", "root");
                String pass = plugin.getConfiguration().getString("database.password", "");
                connection = DriverManager.getConnection(
                    "jdbc:mysql://" + host + ":" + port + "/" + db +
                    "?useSSL=false&autoReconnect=true&characterEncoding=utf8", user, pass);
            } else {
                File f = new File(plugin.getDataFolder(), "social.db");
                connection = DriverManager.getConnection("jdbc:sqlite:" + f.getAbsolutePath());
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "DB connection failed", e);
        }
    }

    private void createTables() {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS friends (" +
                "player_uuid VARCHAR(36) NOT NULL," +
                "friend_uuid VARCHAR(36) NOT NULL," +
                "created_at BIGINT NOT NULL," +
                "PRIMARY KEY (player_uuid, friend_uuid))");

            stmt.execute("CREATE TABLE IF NOT EXISTS friend_requests (" +
                "from_uuid VARCHAR(36) NOT NULL," +
                "to_uuid VARCHAR(36) NOT NULL," +
                "sent_at BIGINT NOT NULL," +
                "PRIMARY KEY (from_uuid, to_uuid))");

            stmt.execute("CREATE TABLE IF NOT EXISTS clans (" +
                "id VARCHAR(36) PRIMARY KEY," +
                "name VARCHAR(32) NOT NULL," +
                "tag VARCHAR(6) NOT NULL," +
                "owner_uuid VARCHAR(36) NOT NULL," +
                "created_at BIGINT NOT NULL," +
                "bank_balance BIGINT NOT NULL DEFAULT 0," +
                "description VARCHAR(256))");

            stmt.execute("CREATE TABLE IF NOT EXISTS clan_members (" +
                "clan_id VARCHAR(36) NOT NULL," +
                "player_uuid VARCHAR(36) NOT NULL," +
                "player_name VARCHAR(16) NOT NULL," +
                "role VARCHAR(16) NOT NULL DEFAULT 'MEMBER'," +
                "joined_at BIGINT NOT NULL," +
                "PRIMARY KEY (clan_id, player_uuid))");

            stmt.execute("CREATE TABLE IF NOT EXISTS clan_invites (" +
                "clan_id VARCHAR(36) NOT NULL," +
                "player_uuid VARCHAR(36) NOT NULL," +
                "invited_by VARCHAR(36) NOT NULL," +
                "sent_at BIGINT NOT NULL," +
                "PRIMARY KEY (clan_id, player_uuid))");

            stmt.execute("CREATE TABLE IF NOT EXISTS player_cache (" +
                "uuid VARCHAR(36) PRIMARY KEY," +
                "name VARCHAR(16) NOT NULL," +
                "last_seen BIGINT NOT NULL)");

        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to create tables", e);
        }
    }

    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) connect();
        } catch (SQLException e) { connect(); }
        return connection;
    }

    public void close() {
        try { if (connection != null && !connection.isClosed()) connection.close(); }
        catch (SQLException e) { e.printStackTrace(); }
    }

    public void upsertPlayerCache(String uuid, String name) {
        try {
            String sql = mysql
                ? "INSERT INTO player_cache (uuid,name,last_seen) VALUES(?,?,?) ON DUPLICATE KEY UPDATE name=?,last_seen=?"
                : "INSERT OR REPLACE INTO player_cache (uuid,name,last_seen) VALUES(?,?,?)";
            PreparedStatement ps = getConnection().prepareStatement(sql);
            ps.setString(1, uuid);
            ps.setString(2, name);
            ps.setLong(3, System.currentTimeMillis());
            if (mysql) { ps.setString(4, name); ps.setLong(5, System.currentTimeMillis()); }
            ps.executeUpdate();
            ps.close();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public String getNameByUuid(String uuid) {
        try (PreparedStatement ps = getConnection().prepareStatement(
                "SELECT name FROM player_cache WHERE uuid=?")) {
            ps.setString(1, uuid);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("name");
        } catch (SQLException e) { e.printStackTrace(); }
        return "Unknown";
    }

    public String getUuidByName(String name) {
        try (PreparedStatement ps = getConnection().prepareStatement(
                "SELECT uuid FROM player_cache WHERE LOWER(name)=LOWER(?)")) {
            ps.setString(1, name);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("uuid");
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public boolean isMysql() { return mysql; }
}
