package io.github.mcengine.mclibs.common.sql;

import io.github.mcengine.mclibs.api.account.Account;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SharedAccountsTest {

    @Test
    void anAccountIsAddedOnceAndCanBeReferenced() throws SQLException {
        Account account = Account.player(UUID.randomUUID());
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
             Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            SharedAccounts.SQLITE.createTable(connection);
            SharedAccounts.SQLITE.createTable(connection);
            statement.execute("CREATE TABLE wallets (account_type " + SharedAccounts.SQLITE.typeColumn()
                    + ", account_uuid " + SharedAccounts.SQLITE.uuidColumn() + ", " + SharedAccounts.FOREIGN_KEY + ")");
            String insert = "INSERT INTO wallets VALUES ('player', '" + account.uuid() + "')";
            assertThrows(SQLException.class, () -> statement.execute(insert));

            SharedAccounts.SQLITE.ensure(connection, account);
            SharedAccounts.SQLITE.ensure(connection, account);
            statement.execute(insert);

            try (ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM accounts")) {
                assertEquals(1, rows.getInt(1));
            }
        }
    }

    @Test
    void everyDialectHasItsSchema() {
        for (SharedAccounts dialect : SharedAccounts.values()) {
            assertNotNull(dialect.typeColumn());
        }
    }
}
