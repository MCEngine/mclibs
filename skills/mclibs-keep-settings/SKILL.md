---
name: mclibs-keep-settings
description: Lets a plugin keep its settings in the database that MCEngine plugins share instead of a config.yml, with encrypted passwords and AI tools to change them. Use it when your plugin has settings, or when all servers of a network must have the same ones.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2027-01-01"
---

# Keep Settings in the Database

Replace `config.yml` with settings that all servers of a network share.

## When to Use

- Your plugin has settings, and an administrator or an AI agent must be able to change them.

Not for much data that changes all the time, such as the money of players. Use a table of your own for that.

## Prerequisites

- Java 25. MCLibs 0.16.0 or newer is a server plugin that must be installed beside yours.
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
    compileOnly 'io.github.mcengine:mclibs-bukkit:0.17.1'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Declare the defaults in your code, as YAML text with a comment above each. The AI reads these comments. Ship no `settings.yml` and no `config.yml`:

```java
package com.example.yourplugin;

final class Defaults {

    static final String YAML = """
        # Seconds a player waits between two duels.
        cooldown_seconds: 30

        # The key of the web shop.
        shop:
          token: ""
        """;

    private Defaults() {
    }
}
```

2. Load them first in `onEnable`. Do not call `saveDefaultConfig`, `saveConfig` or `reloadConfig`:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import org.bukkit.plugin.java.JavaPlugin;

public final class YourPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        PluginSettings.load(this, Defaults.YAML);
        int cooldown = getConfig().getInt("cooldown_seconds");
        getLogger().info("Players wait " + cooldown + " seconds.");
    }
}
```

3. Follow these rules:

- `PluginSettings.load(JavaPlugin, String)` blocks on the database and fills `getConfig()`. Call it again to reload.
- It throws when the database cannot be reached. Let it: Bukkit then disables your plugin, which is safer than running on defaults.
- A setting whose last name is `token`, `password`, `secret`, `key`, `api_key`, `uri`, `connection_string`, `webhook` or `webhook_url` is a credential. It is stored encrypted and the AI never sees it. Name your credentials so.
- An administrator changes settings with `/mclibs settings set YourPlugin <setting> <value>` and types a credential after `/mclibs settings secret YourPlugin <setting>`.
- When a menu or a command of your plugin changes a setting, use `PluginSettings.of("YourPlugin").orElseThrow().change(path, value)`. `getConfig()` has the new value at once, and the database gets it off the game thread. `null` as the value removes an entry of a block. Call it from one thread only.
- What belongs to one server and must work while the shared database is away goes into `LocalData.of(plugin)`: `write(key, text)`, `read()` and `delete(key)`. They block, so call them off the game thread.
- Write no file of your own.
- With the keys `database.type` and `database.{type}.host`, `port`, `database`, `username`, `password` and `ssl` for `mysql` and `postgresql`, or `uri` for `mongodb`, your plugin follows the shared database of MCLibs until someone sets its type.

## Verification

1. Start a server. No `config.yml` appears in the folder of your plugin, and the log shows 30.
2. Run `/mclibs settings set YourPlugin cooldown_seconds 5` in the console and restart. The log shows 5.
