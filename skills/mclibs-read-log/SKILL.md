---
name: mclibs-read-log
description: Lets another plugin read the event log and the audit log that plugins keep in the database of MCLibs, filtered by plugin, type, player, server and time, page by page. Use it when your plugin shows, exports or counts log entries, and not to record any.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-28"
---

# Read a Log

`PluginLogs.entries` reads the entries of one plugin or of all plugins, newest first.

## When to Use

- Your plugin shows or exports what other plugins recorded.
- People who only want to look use `/mclibs log events` or `/mclibs log audit`.

## Prerequisites

- Java 25. MCLibs 0.14.0 or newer is a server plugin that must be installed beside yours.
- `plugin.yml` of your plugin has `depend: [MCLibs]`.
- `build.gradle`. GitHub Packages needs a login: the environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`). Your project already compiles against the Spigot, Paper or Folia API.

```groovy
version = '1.0.0'

repositories {
    maven {
        url = 'https://maven.pkg.github.com/MCEngine/mclibs'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    compileOnly 'io.github.mcengine:mclibs-bukkit:0.13.1'
}
```
- Never shade MCLibs into your jar.

## Steps

1. Ask for the newest entries of one plugin. The answer comes on another thread:

```java
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogQuery;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;

long now = System.currentTimeMillis();
LogQuery lastDay = LogQuery.of("MCEconomy", false, now - 86_400_000L, now, 100);
PluginLogs.entries(lastDay).thenAccept(entries -> {
    for (LogEntry entry : entries) {
        getLogger().info(entry.type() + " by " + entry.actor().name() + " " + entry.attributes());
    }
});
```

`false` reads the event log and `true` the audit log. A plugin name of null reads all plugins.

2. For more filters, use the constructor. Null leaves a filter out:

```java
import io.github.mcengine.mclibs.api.log.LogSeverity;

LogQuery warnings = new LogQuery(false, now - 86_400_000L, now, "MCEconomy", null, player.getUniqueId(), null,
        LogSeverity.WARNING, null, 100);
```

The order is: audit, from, to, plugin, type, player, server, lowest severity, cursor, limit.

3. For the next page, repeat the query with `LogQuery.Cursor.after(entries.getLast())` as the cursor. An empty answer ends the log.

Rules:

- One answer has at most 500 entries.
- The future fails when the log is turned off or the database is away. Handle it with `exceptionally`.
- An entry can name players and what they did. Show it only to people who may read it.
- To touch the world or a player afterwards, go back to their thread first.

## Verification

1. Run `/mclibs version check` and wait 5 seconds.
2. A query for `MCLibs` contains an entry of the type `command.used`.
