---
name: mclibs-store-account
description: Lets another plugin key its database rows by an account in the accounts table that MCEngine plugins share. Use it when your plugin stores per player or per server data in SQLite, MySQL or PostgreSQL.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Store Data for an Account

Tie your rows to the shared `accounts` table.

## When to Use

- Your plugin stores data for a player, the server or another kind of owner in SQL.

## Prerequisites

- Java 25. MCLibs is a server plugin that must be installed beside yours.
- `plugin.yml` of your plugin:

```yaml
depend: [MCLibs]
```

- `build.gradle`. GitHub Packages needs a login: the environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`). Your project already compiles against the Spigot, Paper or Folia API. The server provides Gson; it is needed to compile. `mclibs-common` brings `mclibs-api` with it.

```groovy
repositories {
    mavenCentral()
    maven {
        url = 'https://maven.pkg.github.com/MCEngine/mclibs'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    compileOnly 'io.github.mcengine:mclibs-common:0.11.0'
    compileOnly 'com.google.code.gson:gson:2.15.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.common.MCLibsProvider;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

/** Blocking: call every method from an async task. */
public final class ScoreTable {

    private final SharedAccounts dialect = SharedAccounts.SQLITE;

    public void create(Connection connection) throws SQLException {
        MCLibsProvider.createAccountsTable(dialect, connection);
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS yourplugin_scores ("
                    + "account_type " + dialect.typeColumn() + " NOT NULL, "
                    + "account_uuid " + dialect.uuidColumn() + " NOT NULL, "
                    + "score INTEGER NOT NULL, "
                    + "PRIMARY KEY (account_type, account_uuid), "
                    + SharedAccounts.FOREIGN_KEY + ")");
        }
    }

    public void insert(Connection connection, UUID playerId, int score) throws SQLException {
        Account account = Account.player(playerId);
        MCLibsProvider.ensureAccount(dialect, connection, account);
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO yourplugin_scores (account_type, account_uuid, score) VALUES (?, ?, ?)")) {
            statement.setString(1, account.type());
            MCLibsProvider.bindAccountUuid(dialect, statement, 2, account);
            statement.setInt(3, score);
            statement.executeUpdate();
        }
    }
}
```

2. Use these rules and signatures:

- `Account(String type, UUID uuid)`, in `io.github.mcengine.mclibs.api.account`. `Account.player(UUID)` makes a player account.
- `AccountTypes.PLAYER` is `player`, `AccountTypes.SERVER` is `server`. Your own type, such as `clan`, is lower-case snake_case that starts with a letter, at most 50 characters. `AccountTypes.isValid(String)` checks it; `Account` throws `IllegalArgumentException` otherwise.
- `SharedAccounts`: `SQLITE`, `MYSQL` (also MariaDB), `POSTGRESQL`. Pick the one of your connection.
- `typeColumn()` and `uuidColumn()` give the column types. `FOREIGN_KEY` expects columns named `account_type` and `account_uuid`.
- `MCLibsProvider.createAccountsTable(SharedAccounts, Connection)`, `ensureAccount(SharedAccounts, Connection, Account)`, `bindAccountUuid(SharedAccounts, PreparedStatement, int, Account)`. All throw `SQLException`.
- Never create, alter or drop `accounts` yourself. Call `ensureAccount` before the first row of an account.
- `MCLibsProvider.accountNames(SharedAccounts)` gives the shared `account_names` table, which finds accounts by a unique name: `create`, `find`, `search`, `name` and `set`.
- All of it is blocking JDBC. Never call it on a game or region thread.
- You bring the JDBC driver and the connection. MCLibs opens none.

## Verification

1. Run `create` twice on an empty SQLite file. It succeeds both times.
2. Run `insert` for a player. `accounts` has one row with type `player`.
