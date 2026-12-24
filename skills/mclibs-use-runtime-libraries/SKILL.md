---
name: mclibs-use-runtime-libraries
description: Lets another plugin use HikariCP, a SQLite, MySQL, PostgreSQL or MongoDB driver or BouncyCastle that MCLibs already loads, without a libraries block. Use it when your plugin talks to a database.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Use a Database Driver Without Listing It

MCLibs lets the server download the usual runtime libraries once. Your plugin uses the same classes.

## When to Use

- Your plugin opens a SQLite, MySQL, PostgreSQL or MongoDB database, or needs BouncyCastle.

## Prerequisites

- Java 25. MCLibs 0.7.0 or newer is a server plugin that must be installed beside yours.
- `plugin.yml` of your plugin, with no `libraries` entry for anything in the table below:

```yaml
depend: [MCLibs]
```

- `build.gradle`. Your project already compiles against the Spigot, Paper or Folia API. Take only the lines you use, and never shade them:

```groovy
repositories {
    mavenCentral()
}

dependencies {
    compileOnly 'com.zaxxer:HikariCP:7.1.0'
    compileOnly 'org.xerial:sqlite-jdbc:3.55.0.0'
    compileOnly 'com.mysql:mysql-connector-j:26.10.0'
    compileOnly 'org.postgresql:postgresql:42.7.15'
    compileOnly 'org.mongodb:mongodb-driver-sync:5.17.0'
    compileOnly 'org.bouncycastle:bcprov-jdk18on:1.87'
}
```

| Library | JDBC driver class | JDBC address |
|---------|-------------------|--------------|
| `sqlite-jdbc` | `org.sqlite.JDBC` | `jdbc:sqlite:{file}` |
| `mysql-connector-j` | `com.mysql.cj.jdbc.Driver` | `jdbc:mysql://{host}:{port}/{database}` |
| `postgresql` | `org.postgresql.Driver` | `jdbc:postgresql://{host}:{port}/{database}` |

## Steps

1. Open the pool with the driver class named. Without the name, `DriverManager` may not find a driver that a plugin loaded.

```java
package com.example.yourplugin;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import io.github.mcengine.mclibs.common.MCLibsProvider;

public final class Database {

    /** Connects to the database: call from an async task, and close the result in onDisable. */
    public static HikariDataSource open(String host, int port, String database, String user, String password) {
        HikariConfig config = new HikariConfig();
        config.setDriverClassName("org.postgresql.Driver");
        config.setJdbcUrl(MCLibsProvider.postgresqlUrl(host, port, database, false));
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(4);
        return new HikariDataSource(config);
    }
}
```

2. Use these rules:

- `MCLibsProvider.mysqlUrl` and `postgresqlUrl` `(String host, int port, String database, boolean verifyTls)` build the address. The connection is encrypted when the server can, and a dead connection ends after 30 seconds. Pass `true` to refuse a server without a valid certificate. They are in `io.github.mcengine:plugin-libs-common:0.6.0` from `https://maven.pkg.github.com/MCEngine/plugin-libs`, which needs a GitHub login.
- For MongoDB, call `com.mongodb.client.MongoClients.create(uri)`. No driver class is needed.
- Never query on a game thread.
- Spigot and Paper ship their own SQLite and MySQL drivers. Their classes win, so the version can differ from the one you compile against.
- A library that is not in the list above still goes into `libraries` of your own `plugin.yml`.

## Verification

1. Start the server. MCLibs logs one `Loaded library` line for each library.
2. `Database.open(...)` returns without `ClassNotFoundException`, and `getConnection().isValid(2)` is true.
