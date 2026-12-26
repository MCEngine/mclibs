---
name: mclibs-unload-worlds
description: Lets another plugin unload worlds nobody is in, and bring a player back to the place they left, with MCLibs. Use it when your plugin loads worlds of its own.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-25"
---

# Unload Empty Worlds

Unload the worlds of your plugin after some minutes without a player, and send a player who left there back.

## When to Use

- Your plugin creates or loads worlds that are often empty.

## Prerequisites

- Java 25. MCLibs is a server plugin that must be installed beside yours.
- `plugin.yml` of your plugin:

```yaml
depend: [MCLibs]
```

- `build.gradle`. GitHub Packages needs a login: the environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`). Your project already compiles against the Spigot, Paper or Folia API. `mclibs-bukkit` brings `mclibs-common` and `mclibs-api` with it.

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
    compileOnly 'io.github.mcengine:mclibs-bukkit:0.12.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class, and register it as a listener. `load` is your own code that loads a world:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.world.IdleWorlds;
import io.github.mcengine.mclibs.bukkit.world.LastPlace;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.time.Duration;
import java.util.function.Function;

public final class EmptyWorlds implements Listener {

    private final IdleWorlds idle;
    private final PlatformScheduler scheduler;
    private final Function<String, World> load;

    public EmptyWorlds(PlatformScheduler scheduler, Function<String, World> load) {
        this.scheduler = scheduler;
        this.load = load;
        this.idle = new IdleWorlds(scheduler, Duration.ofMinutes(5),
                world -> world.getName().startsWith("yourplugin_"), world -> Bukkit.unloadWorld(world, true));
        this.idle.start();
    }

    public void stop() {
        idle.stop();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        LastPlace.remember(event.getPlayer());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        LastPlace.missed(event.getPlayer())
                .filter(place -> place.worldName().startsWith("yourplugin_"))
                .ifPresent(place -> scheduler.runGlobal(() -> {
                    World world = load.apply(place.worldName());
                    if (world != null) {
                        scheduler.teleport(event.getPlayer(), place.at(world));
                    }
                }));
    }
}
```

2. Call `stop()` in `onDisable`.
3. Use these rules:

- Watch only worlds your plugin loaded. Another plugin may need its own world.
- `IdleWorlds` calls your code on the global thread, and again after the same time when the world stays loaded.
- `Duration.ZERO` never unloads. On Folia nothing happens, because Folia cannot unload a world.
- `LastPlace.missed(Player)` is empty when the world is loaded, because the server already put the player there.
- Check that the player may still enter the world before you send them back.

## Verification

1. Enter a world of your plugin, leave it and wait five minutes. The world is unloaded.
2. Leave the server inside such a world, wait until it is unloaded and join again. You stand where you left.
