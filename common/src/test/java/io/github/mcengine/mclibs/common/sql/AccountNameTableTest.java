package io.github.mcengine.mclibs.common.sql;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountNameTakenException;
import io.github.mcengine.mclibs.api.account.NamedAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountNameTableTest {

    private final AccountNameTable names = new AccountNameTable(SharedAccounts.SQLITE);
    private Connection connection;

    @BeforeEach
    void open() throws SQLException {
        this.connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        SharedAccounts.SQLITE.createTable(this.connection);
        this.names.create(this.connection);
        this.names.create(this.connection);
    }

    @AfterEach
    void close() throws SQLException {
        this.connection.close();
    }

    private Account account(String type) throws SQLException {
        Account account = new Account(type, UUID.randomUUID());
        SharedAccounts.SQLITE.ensure(this.connection, account);
        return account;
    }

    @Test
    void aNameIsUniqueWithinItsTypeAndFreeAgainOnceTakenAway() throws SQLException {
        Account first = account("party");
        Account second = account("party");
        assertEquals("the-boys", this.names.set(this.connection, first, "The Boys"));
        assertThrows(AccountNameTakenException.class, () -> this.names.set(this.connection, second, "the-boys"));
        this.names.set(this.connection, account("clan"), "the-boys");
        assertEquals(Optional.of(first), this.names.find(this.connection, "party", "The boys"));

        assertNull(this.names.set(this.connection, first, null));
        this.names.set(this.connection, second, "the-boys");
        assertEquals(Optional.of(second), this.names.find(this.connection, "party", "the-boys"));
        assertEquals(Optional.empty(), this.names.name(this.connection, first));
    }

    @Test
    void aPlayerTakesTheNameFromItsOlderHolder() throws SQLException {
        Account old = account("player");
        Account now = account("player");
        this.names.set(this.connection, old, "Steve");
        this.names.set(this.connection, now, "steve");
        assertEquals(Optional.of(now), this.names.find(this.connection, "player", "STEVE"));
        assertEquals(Optional.empty(), this.names.name(this.connection, old));
    }

    @Test
    void aSearchTakesNoPatternFromTheText() throws SQLException {
        Account player = account("player");
        this.names.set(this.connection, player, "a_b");
        this.names.set(this.connection, account("player"), "acb");
        assertEquals(List.of(new NamedAccount(player, "a_b")), this.names.search(this.connection, "player", "A_", 10));
        assertEquals(2, this.names.search(this.connection, "player", "", 10).size());
        assertEquals(1, this.names.search(this.connection, "player", null, 0).size());
        assertEquals(List.of(), this.names.search(this.connection, "player", "%", 10));
    }
}
