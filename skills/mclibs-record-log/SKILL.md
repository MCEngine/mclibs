---
name: mclibs-record-log
description: Lets another plugin keep an event log and an audit log in the database of MCLibs, with a log command, an AI tool, and automatic entries for commands and storage calls. Use it when your plugin should record what happens and who changed what, and not to read a log.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-28"
---

# Record a Log

`PluginLogs` gives a plugin its log. MCLibs stores the entries, waits while the database is away, deletes old ones and shows them with `/{command} log`.

## When to Use

- Something happens that an owner may ask about later: a purchase, a reward, a change of a setting.
- Not for debug lines, and never for chat, prompts, passwords, tokens, addresses, coordinates or the contents of items.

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
    compileOnly 'io.github.mcengine:mclibs-bukkit:0.14.0'
}
```
- Never shade MCLibs into your jar.

## Steps

1. In `plugin.yml`, declare a node that ends in `.log` and add it to the nodes of your command:

```yaml
commands:
  shop:
    usage: /shop help
    permission: example.shop.use;example.shop.log
permissions:
  example.shop.log:
    default: op
```

2. In `onEnable`, after the command has its executor and its tab completer, turn the log on. The third argument is the node without `.log`:

```java
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.log.PluginLog;

PluginLog log = PluginLogs.of(this);
PluginLogs.enable(this, "shop", "example.shop");
```

This also records every use of the commands in `plugin.yml`, every menu with an `InventoryHolder` of your plugin, the warnings of your logger, and the start and stop of the plugin.

3. Record what happens. `activity` and `operation` go to the event log, `integrity` is for what went wrong, `audit` is for who changed what:

```java
log.record(LogDraft.activity("item.bought").player(player.getUniqueId()).with("item", "stone").with("amount", 3));
log.record(LogDraft.audit("price.changed").with("item", "stone").with("before", 5).with("after", 7));
```

4. Optional: have every change of your storage recorded, with failures and slow calls. The storage is an interface, and its methods return a value or a `CompletableFuture`:

```java
ShopStorage watched = log.observe(ShopStorage.class, storage, (method, arguments, answer) -> switch (method) {
    case "setPrice" -> LogDraft.audit("price.changed").with("item", arguments[0]).with("after", arguments[1]);
    default -> null;
});
```

Use `watched` instead of `storage` from then on. Give null for a method that only reads. `answer` is null when the call failed.

5. The log knows who caused an entry: the sender of the command, the player of the event, or the AI of a player. The scheduler of MCLibs passes this on. With another executor, pass it on yourself:

```java
import io.github.mcengine.mclibs.common.log.LogContext;

executor.execute(LogContext.keep(() -> storage.setPrice("stone", 7)));
```

Rules:

- `record` never waits and never throws because of the database. Call it from any thread.
- A type is `{what}.{happened}`, lower case, up to 64 signs, such as `item.bought`.
- An entry holds up to 32 details of up to 500 signs. Longer text is cut, and a detail that is null is left out.

## Verification

1. Buy something, wait 5 seconds and run `/shop log events`. It shows `item.bought` and `command.used`.
2. A player without `example.shop.log` does not see `log` in the tab completion.
