---
name: mclibs-schedule-task
description: Lets another plugin run its work on the right thread of SpigotMC, PaperMC and Folia with the scheduler of MCLibs. Use it when your plugin must run async work, touch a player or block from a callback, or repeat a task.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Schedule a Task on Any Server

Run work on the thread that owns it, with one code path for Spigot, Paper and Folia.

## When to Use

- A future or async task finished and you must touch a player, entity, block or world.
- Your plugin needs a delayed or repeating task that also works on Folia.

## Prerequisites

- Java 25. MCLibs is a server plugin that must be installed beside yours.
- `plugin.yml` of your plugin:

```yaml
depend: [MCLibs]
```

- `build.gradle`. GitHub Packages needs a login: the environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`). Your project already compiles against the Spigot, Paper or Folia API. `plugin-libs-bukkit` brings `plugin-libs-common` and `plugin-libs-api` with it.

```groovy
repositories {
    mavenCentral()
    maven {
        url = 'https://maven.pkg.github.com/MCEngine/plugin-libs'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.7.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformTask;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;

/** Create one in onEnable and keep it. */
public final class Tasks {

    private final PlatformScheduler scheduler;
    private PlatformTask timer;

    public Tasks(Plugin plugin) {
        this.scheduler = PlatformSchedulers.create(plugin);
    }

    /** Loads off the game threads, then answers on the thread that owns the player. */
    public void loadAndTell(Player player) {
        CompletableFuture.supplyAsync(() -> "Loaded", scheduler::runAsync)
                .thenAccept(text -> scheduler.runForEntity(player, () -> player.sendMessage(text)));
    }

    /** Repeats every second on the global thread. */
    public void start(Runnable task) {
        timer = scheduler.runGlobalTimer(task, 20L, 20L);
    }

    /** Call from onDisable. */
    public void stop() {
        if (timer != null) {
            timer.cancel();
        }
    }
}
```

2. Use these rules and signatures:

Functions of `PlatformScheduler`. Ticks and periods below one become one.

| Function | Runs on |
|---|---|
| `void runAsync(Runnable task)` | No game thread |
| `PlatformTask runAsyncTimer(Runnable task, long delayMillis, long periodMillis)` | No game thread, repeating |
| `void runForEntity(Entity entity, Runnable task)` | The thread of the entity. Never runs when the entity is gone |
| `void runForEntity(Entity entity, Runnable task, Runnable retired)` | As above, and `retired` runs when the entity is gone. It may be `null` |
| `void runForEntityLater(Entity entity, Runnable task, long delayTicks)` | The thread of the entity, later |
| `void runAtLocation(Location location, Runnable task)` | The thread of that region |
| `void runGlobal(Runnable task)` / `void runGlobalLater(Runnable task, long delayTicks)` | The global thread |
| `PlatformTask runGlobalTimer(Runnable task, long delayTicks, long periodTicks)` | The global thread, repeating |
| `void runForSender(CommandSender sender, Runnable task)` | The thread of the player, or the global thread for the console |
| `CompletableFuture<Boolean> teleport(Entity entity, Location target)` | Moves the entity. The future holds whether it moved |
| `boolean owns(Entity)`, `boolean owns(Location)`, `boolean ownsGlobal()` | Whether this thread owns the target |
| `void executeForEntity(Entity, Runnable)`, `executeAtLocation(Location, Runnable)`, `executeGlobal(Runnable)` | At once when this thread owns the target, else queued |
| `boolean isRegionized()` | `true` on Folia, where worlds cannot load or unload while it runs |

- `run` functions always queue, even on the right thread.
- A player counts as gone when offline, not when dead.
- `PlatformTask.cancel()` may be called twice.
- Spigot and Paper have one main thread. Folia has none, so never use `Bukkit.getScheduler()`.

## Verification

1. Call `loadAndTell` for an online player on Paper and on Folia. The player reads `Loaded` and the log has no thread error.
2. Call `start` with a logging task. It logs once a second until `stop`.
