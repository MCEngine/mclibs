package io.github.mcengine.mclibs.common.log;

import com.google.gson.JsonParser;
import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.api.log.LogCategory;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogQuery;
import io.github.mcengine.mclibs.api.log.LogSeverity;
import io.github.mcengine.mclibs.common.settings.SettingsStoreException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Keeps the entries in SQLite, MySQL, MariaDB or PostgreSQL. It makes its table when it is first used. */
public final class SqlLogStore implements LogStore {

    private static final String COLUMNS = "id, plugin, plugin_version, event_type, category, severity, source, occurred_at, "
            + "server_id, instance_id, player_id, actor_type, actor_id, actor_name, correlation_id, attributes";
    private static final int COLUMN_COUNT = COLUMNS.split(", ").length;

    /** The columns of each index. */
    private static final List<String> INDEXES = List.of("plugin, is_audit, occurred_at, id", "is_audit, occurred_at, id",
            "player_id, occurred_at", "actor_id, occurred_at");

    private final String url;
    private final String username;
    private final String password;
    private final boolean mysql;
    private volatile boolean ready;

    /**
     * @param driver   The class of the database driver.
     * @param url      The address of the database.
     * @param username The user; null for SQLite.
     * @param password The password; null for SQLite.
     */
    public SqlLogStore(String driver, String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
        this.mysql = url.startsWith("jdbc:mysql:");
        try {
            // The server loads the drivers late, so they do not register themselves.
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new SettingsStoreException("The database driver " + driver + " is missing", e);
        }
    }

    @FunctionalInterface
    private interface Work<T> {
        T on(Connection connection) throws SQLException;
    }

    private void createTable(Connection connection) throws SQLException {
        StringBuilder table = new StringBuilder("CREATE TABLE IF NOT EXISTS plugin_log (id VARCHAR(36) NOT NULL PRIMARY KEY, "
                + "plugin VARCHAR(64) NOT NULL, plugin_version VARCHAR(64) NOT NULL, is_audit SMALLINT NOT NULL, "
                + "event_type VARCHAR(64) NOT NULL, category VARCHAR(16) NOT NULL, severity VARCHAR(16) NOT NULL, "
                + "source VARCHAR(32) NOT NULL, occurred_at BIGINT NOT NULL, server_id VARCHAR(36) NOT NULL, "
                + "instance_id VARCHAR(36) NOT NULL, player_id VARCHAR(36), actor_type VARCHAR(16) NOT NULL, "
                + "actor_id VARCHAR(36), actor_name VARCHAR(64), correlation_id VARCHAR(36), attributes ")
                .append(this.mysql ? "LONGTEXT" : "TEXT").append(" NOT NULL");
        // MySQL cannot say "if not exists" for an index, so its indexes are made with the table.
        if (this.mysql) {
            INDEXES.forEach(columns -> table.append(", INDEX (").append(columns).append(')'));
        }
        table.append(this.mysql ? ") CHARACTER SET utf8mb4 COLLATE utf8mb4_bin" : ")");
        try (Statement statement = connection.createStatement()) {
            statement.execute(table.toString());
            for (int i = 0; i < INDEXES.size() && !this.mysql; i++) {
                statement.execute("CREATE INDEX IF NOT EXISTS ix_plugin_log_" + i + " ON plugin_log (" + INDEXES.get(i) + ')');
            }
        }
    }

    @Override
    public void record(List<LogEntry> entries) {
        String places = String.join(", ", Collections.nCopies(COLUMN_COUNT + 1, "?"));
        run("store the log", connection -> {
            connection.setAutoCommit(false);
            try (PreparedStatement insert = connection.prepareStatement("INSERT INTO plugin_log (" + COLUMNS + ", is_audit) VALUES ("
                    + places + ") " + (this.mysql ? "ON DUPLICATE KEY UPDATE id = id" : "ON CONFLICT (id) DO NOTHING"))) {
                for (LogEntry entry : entries) {
                    bind(insert, entry);
                    insert.addBatch();
                }
                insert.executeBatch();
            }
            connection.commit();
            return null;
        });
    }

    private static void bind(PreparedStatement insert, LogEntry entry) throws SQLException {
        String[] texts = {entry.id().toString(), entry.plugin(), entry.pluginVersion(), entry.type(), entry.category().code(),
                entry.severity().code(), entry.source(), null, entry.serverId().toString(), entry.instanceId().toString(),
                LogCodec.text(entry.playerId()), entry.actor().type(), LogCodec.text(entry.actor().id()), entry.actor().name(),
                LogCodec.text(entry.correlationId()), LogCodec.attributes(entry.attributes())};
        for (int i = 0; i < texts.length; i++) {
            insert.setString(i + 1, texts[i]);
        }
        insert.setLong(8, entry.occurredAt());
        insert.setInt(COLUMN_COUNT + 1, entry.category() == LogCategory.AUDIT ? 1 : 0);
    }

    @Override
    public List<LogEntry> find(LogQuery query) {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM plugin_log WHERE is_audit = ? AND occurred_at >= ? AND occurred_at < ?");
        LogQuery.Cursor before = query.before();
        // The bound moves to the cursor, or the database reads every page before this one again.
        long to = before == null ? query.to() : Math.min(query.to(), before.at() + 1);
        List<Object> values = new ArrayList<>(List.of(query.audit() ? 1 : 0, query.from(), to));
        filter(sql, values, "plugin", query.plugin());
        filter(sql, values, "event_type", query.type());
        filter(sql, values, "server_id", LogCodec.text(query.serverId()));
        if (query.playerId() != null) {
            sql.append(" AND (player_id = ? OR actor_id = ?)");
            values.addAll(Collections.nCopies(2, query.playerId().toString()));
        }
        if (query.minSeverity() != null) {
            List<LogSeverity> wanted = query.minSeverity().andAbove();
            sql.append(" AND severity IN (").append(String.join(", ", Collections.nCopies(wanted.size(), "?"))).append(')');
            wanted.forEach(severity -> values.add(severity.code()));
        }
        if (before != null) {
            sql.append(" AND (occurred_at < ? OR (occurred_at = ? AND id < ?))");
            values.addAll(List.of(before.at(), before.at(), before.id().toString()));
        }
        sql.append(" ORDER BY occurred_at DESC, id DESC LIMIT ").append(query.limit());
        return run("read the log", connection -> {
            List<LogEntry> entries = new ArrayList<>();
            try (PreparedStatement select = prepare(connection, sql.toString(), values); ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    entries.add(read(rows));
                }
            }
            return entries;
        });
    }

    private static void filter(StringBuilder sql, List<Object> values, String column, String value) {
        if (value != null) {
            sql.append(" AND ").append(column).append(" = ?");
            values.add(value);
        }
    }

    private static PreparedStatement prepare(Connection connection, String sql, List<Object> values) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < values.size(); i++) {
            statement.setObject(i + 1, values.get(i));
        }
        return statement;
    }

    private static LogEntry read(ResultSet row) throws SQLException {
        return new LogEntry(LogCodec.id(row.getString("id")), row.getString("plugin"), row.getString("plugin_version"),
                row.getString("event_type"), LogCategory.of(row.getString("category")), LogSeverity.of(row.getString("severity")),
                row.getString("source"), row.getLong("occurred_at"), LogCodec.id(row.getString("server_id")),
                LogCodec.id(row.getString("instance_id")), LogCodec.id(row.getString("player_id")),
                new LogActor(row.getString("actor_type"), LogCodec.id(row.getString("actor_id")), row.getString("actor_name")),
                LogCodec.id(row.getString("correlation_id")),
                LogCodec.attributes(JsonParser.parseString(row.getString("attributes")).getAsJsonObject()));
    }

    @Override
    public int prune(boolean audit, long before) {
        return run("delete old entries of the log", connection -> {
            int log = audit ? 1 : 0;
            long bound = before;
            try (PreparedStatement last = prepare(connection, "SELECT occurred_at FROM plugin_log WHERE is_audit = ? AND occurred_at < ? "
                    + "ORDER BY occurred_at LIMIT 1 OFFSET " + (MAX_PRUNE - 1), List.of(log, before)); ResultSet row = last.executeQuery()) {
                if (row.next()) {
                    bound = row.getLong(1) + 1;
                }
            }
            try (PreparedStatement delete = prepare(connection, "DELETE FROM plugin_log WHERE is_audit = ? AND occurred_at < ?",
                    List.of(log, bound))) {
                return delete.executeUpdate();
            }
        });
    }

    private <T> T run(String task, Work<T> work) {
        try (Connection connection = DriverManager.getConnection(this.url, this.username, this.password)) {
            if (!this.ready) {
                createTable(connection);
                this.ready = true;
            }
            return work.on(connection);
        } catch (SQLException e) {
            String message = "Could not " + task + ": " + e.getMessage();
            String state = e.getSQLState();
            if (state != null && (state.startsWith("22") || state.startsWith("23"))) {
                throw new LogRefusedException(message, e);
            }
            throw new SettingsStoreException(message, e);
        }
    }
}
