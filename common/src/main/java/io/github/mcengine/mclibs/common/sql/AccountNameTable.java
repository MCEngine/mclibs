package io.github.mcengine.mclibs.common.sql;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountNameTakenException;
import io.github.mcengine.mclibs.api.account.AccountNames;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcengine.mclibs.api.account.NamedAccount;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The shared {@code account_names} table: the unique name of each account,
 * beside the {@code accounts} table. Every function blocks and uses the
 * caller's transaction.
 */
public final class AccountNameTable {

    /** The most results of one search. */
    public static final int MAX_RESULTS = 100;

    /** What SQLite reports for a broken constraint; it gives no SQL state. */
    private static final int SQLITE_CONSTRAINT = 19;

    private final SharedAccounts dialect;

    /**
     * @param dialect The database of the connections.
     */
    public AccountNameTable(SharedAccounts dialect) {
        this.dialect = dialect;
    }

    /**
     * Creates the table when it does not exist. The {@code accounts} table must exist.
     *
     * @param connection The connection.
     * @throws SQLException When the statement fails.
     */
    public void create(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(this.dialect.createNamesSql());
        }
    }

    /**
     * Finds an account by its name.
     *
     * @param connection The connection.
     * @param type       The account type.
     * @param name       The name as a person typed it.
     * @return The account, or empty.
     * @throws SQLException When the query fails.
     */
    public Optional<Account> find(Connection connection, String type, String name) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT account_uuid FROM account_names WHERE account_type = ? AND name = ?")) {
            query.setString(1, type);
            query.setString(2, AccountNames.of(type, name));
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? Optional.of(new Account(type, UUID.fromString(row.getString(1)))) : Optional.empty();
            }
        }
    }

    /**
     * Searches accounts by a part of their name.
     *
     * @param connection The connection.
     * @param type       The account type.
     * @param text       The part; empty finds all.
     * @param limit      The most results, held between 1 and {@link #MAX_RESULTS}.
     * @return The accounts, by name.
     * @throws SQLException When the query fails.
     */
    public List<NamedAccount> search(Connection connection, String type, String text, int limit) throws SQLException {
        String part = AccountNames.searchable(type, text).replaceAll("[!%_]", "!$0");
        try (PreparedStatement query = connection.prepareStatement("SELECT account_uuid, name FROM account_names "
                + "WHERE account_type = ? AND name LIKE ? ESCAPE '!' ORDER BY name LIMIT ?")) {
            query.setString(1, type);
            query.setString(2, "%" + part + "%");
            query.setInt(3, Math.clamp(limit, 1, MAX_RESULTS));
            try (ResultSet rows = query.executeQuery()) {
                List<NamedAccount> found = new ArrayList<>();
                while (rows.next()) {
                    found.add(new NamedAccount(new Account(type, UUID.fromString(rows.getString(1))), rows.getString(2)));
                }
                return found;
            }
        }
    }

    /**
     * Reads an account's name.
     *
     * @param connection The connection.
     * @param account    The account.
     * @return The name, or empty.
     * @throws SQLException When the query fails.
     */
    public Optional<String> name(Connection connection, Account account) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT name FROM account_names WHERE account_type = ? AND account_uuid = ?")) {
            query.setString(1, account.type());
            this.dialect.bindUuid(query, 2, account);
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? Optional.of(row.getString(1)) : Optional.empty();
            }
        }
    }

    /**
     * Names an account. The account must exist, see {@link SharedAccounts#ensure}.
     * Run it in a transaction: it is more than one statement. A player takes the
     * name from an older player who had it, because Minecraft gave it to them.
     *
     * @param connection The connection.
     * @param account    The account.
     * @param text       The name as a person typed it, or {@code null} to take the name away.
     * @return The stored name, or {@code null}.
     * @throws AccountNameTakenException When another account of the type has the name.
     * @throws SQLException              When a statement fails.
     */
    public String set(Connection connection, Account account, String text) throws SQLException {
        String name = text == null ? null : AccountNames.of(account.type(), text);
        if (name != null && name.equals(name(connection, account).orElse(null))) {
            return name;
        }
        if (name != null && AccountTypes.PLAYER.equals(account.type())) {
            try (PreparedStatement delete = connection.prepareStatement(
                    "DELETE FROM account_names WHERE account_type = ? AND name = ?")) {
                delete.setString(1, account.type());
                delete.setString(2, name);
                delete.executeUpdate();
            }
        }
        try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM account_names WHERE account_type = ? AND account_uuid = ?")) {
            delete.setString(1, account.type());
            this.dialect.bindUuid(delete, 2, account);
            delete.executeUpdate();
        }
        if (name != null) {
            insert(connection, account, name);
        }
        return name;
    }

    private void insert(Connection connection, Account account, String name) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO account_names (account_type, account_uuid, name) VALUES (?, ?, ?)")) {
            insert.setString(1, account.type());
            this.dialect.bindUuid(insert, 2, account);
            insert.setString(3, name);
            insert.executeUpdate();
        } catch (SQLException e) {
            boolean taken = e.getSQLState() == null ? e.getErrorCode() == SQLITE_CONSTRAINT : e.getSQLState().startsWith("23");
            if (taken) {
                throw new AccountNameTakenException(name);
            }
            throw e;
        }
    }
}
