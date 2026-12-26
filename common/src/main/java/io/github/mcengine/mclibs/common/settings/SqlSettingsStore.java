package io.github.mcengine.mclibs.common.settings;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * Keeps settings in SQLite, MySQL, MariaDB or PostgreSQL. Settings are read at start and changed by
 * hand, so each call opens its own connection and no pool waits in between.
 */
public final class SqlSettingsStore implements SettingsStore {

    private static final String BELOW = "plugin = ? AND (setting = ? OR setting LIKE ? ESCAPE '!')";

    private final String url;
    private final String username;
    private final String password;

    /**
     * Creates the table when it is missing.
     *
     * @param driver   The class of the JDBC driver.
     * @param url      The JDBC address.
     * @param username The user; null for SQLite.
     * @param password The password; null for SQLite.
     */
    public SqlSettingsStore(String driver, String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
        try {
            // The server loads the drivers late, so they do not register themselves.
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new SettingsStoreException("The database driver " + driver + " is missing", e);
        }
        boolean mysql = url.startsWith("jdbc:mysql:");
        run("create the settings table", connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE IF NOT EXISTS plugin_settings ("
                        + "plugin VARCHAR(64) NOT NULL, setting VARCHAR(" + MAX_PATH + ") NOT NULL, "
                        + "value " + (mysql ? "LONGTEXT" : "TEXT") + " NOT NULL, PRIMARY KEY (plugin, setting))"
                        + (mysql ? " CHARACTER SET utf8mb4 COLLATE utf8mb4_bin" : ""));
            }
            return null;
        });
    }

    @FunctionalInterface
    private interface Work<T> {
        T on(Connection connection) throws SQLException;
    }

    @Override
    public Map<String, String> read(String plugin) {
        return run("read the settings", connection -> {
            Map<String, String> settings = new HashMap<>();
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT setting, value FROM plugin_settings WHERE plugin = ?")) {
                query.setString(1, plugin);
                try (ResultSet rows = query.executeQuery()) {
                    while (rows.next()) {
                        settings.put(rows.getString(1), rows.getString(2));
                    }
                }
            }
            return settings;
        });
    }

    @Override
    public void write(String plugin, String path, String json) {
        run("save a setting", connection -> {
            connection.setAutoCommit(false);
            deleteBelow(connection, plugin, path);
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO plugin_settings (plugin, setting, value) VALUES (?, ?, ?)")) {
                insert.setString(1, plugin);
                insert.setString(2, path);
                insert.setString(3, json);
                insert.executeUpdate();
            }
            connection.commit();
            return null;
        });
    }

    @Override
    public void delete(String plugin, String path) {
        run("reset a setting", connection -> {
            deleteBelow(connection, plugin, path);
            return null;
        });
    }

    private static void deleteBelow(Connection connection, String plugin, String path) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM plugin_settings WHERE " + BELOW)) {
            delete.setString(1, plugin);
            delete.setString(2, path);
            delete.setString(3, path.replace("!", "!!").replace("%", "!%").replace("_", "!_") + ".%");
            delete.executeUpdate();
        }
    }

    /** A connection that closes without a commit takes its changes back. */
    private <T> T run(String task, Work<T> work) {
        try (Connection connection = DriverManager.getConnection(this.url, this.username, this.password)) {
            return work.on(connection);
        } catch (SQLException e) {
            throw new SettingsStoreException("Could not " + task + ": " + e.getMessage(), e);
        }
    }
}
