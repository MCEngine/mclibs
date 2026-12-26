package io.github.mcengine.mclibs.common.sql;

import io.github.mcengine.mclibs.api.account.Account;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * The {@code accounts} table every plugin on one database shares, per SQL
 * dialect. Plugins reference it with {@link #FOREIGN_KEY}, so this is the only
 * place its columns are written.
 */
public enum SharedAccounts {
    /** SQLite. */
    SQLITE("sqlite", "INSERT OR IGNORE INTO accounts (account_type, account_uuid) VALUES (?, ?)", "TEXT", "TEXT"),
    /** MySQL and MariaDB. */
    MYSQL("mysql", "INSERT IGNORE INTO accounts (account_type, account_uuid) VALUES (?, ?)",
            "VARCHAR(50)", "VARCHAR(36)"),
    /** PostgreSQL. */
    POSTGRESQL("postgresql", "INSERT INTO accounts (account_type, account_uuid) VALUES (?, ?) "
            + "ON CONFLICT (account_type, account_uuid) DO NOTHING", "VARCHAR(50)", "UUID");

    /** The table constraint that ties a row to its account. */
    public static final String FOREIGN_KEY = "FOREIGN KEY (account_type, account_uuid) "
            + "REFERENCES accounts (account_type, account_uuid)";

    private final String createSql;
    private final String createNamesSql;
    private final String insertSql;
    private final String typeColumn;
    private final String uuidColumn;

    SharedAccounts(String dialect, String insertSql, String typeColumn, String uuidColumn) {
        this.createSql = read("/schema/accounts/" + dialect + ".sql");
        this.createNamesSql = read("/schema/account_names/" + dialect + ".sql");
        this.insertSql = insertSql;
        this.typeColumn = typeColumn;
        this.uuidColumn = uuidColumn;
    }

    /** {@return the SQL type of an {@code account_type} column} */
    public String typeColumn() {
        return this.typeColumn;
    }

    /** {@return the SQL type of an {@code account_uuid} column} */
    public String uuidColumn() {
        return this.uuidColumn;
    }

    /** {@return the statement that creates the {@code account_names} table} */
    String createNamesSql() {
        return this.createNamesSql;
    }

    /**
     * Creates the table when it does not exist.
     *
     * @param connection The connection.
     * @throws SQLException When the statement fails.
     */
    public void createTable(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(this.createSql);
        }
    }

    /**
     * Adds an account when it is not there yet, so rows can reference it.
     *
     * @param connection The connection; the caller's transaction is kept.
     * @param account    The account.
     * @throws SQLException When the statement fails.
     */
    public void ensure(Connection connection, Account account) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(this.insertSql)) {
            statement.setString(1, account.type());
            bindUuid(statement, 2, account);
            statement.executeUpdate();
        }
    }

    /**
     * Binds an account's UUID the way this dialect stores it.
     *
     * @param statement The statement.
     * @param index     The parameter index.
     * @param account   The account.
     * @throws SQLException When the value cannot be bound.
     */
    public void bindUuid(PreparedStatement statement, int index, Account account) throws SQLException {
        if (this == POSTGRESQL) {
            statement.setObject(index, account.uuid());
        } else {
            statement.setString(index, account.uuid().toString());
        }
    }

    private static String read(String resource) {
        try (InputStream in = SharedAccounts.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Missing resource " + resource);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
