---
name: mclibs-send-message
description: Lets another plugin send chat messages behind its name with the colors MCEngine plugins use, and strip colors from player text, with MCLibs. Use it when your plugin answers commands or tells players something.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Send a Chat Message

Send information, success and error messages that look the same as in other plugins.

## When to Use

- Your plugin answers a command or tells a player something.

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

import io.github.mcengine.mclibs.bukkit.message.Messages;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

public final class Replies {

    private final Messages messages = Messages.of(ChatColor.AQUA, "YourPlugin");

    public void named(CommandSender sender, String itemName) {
        if (itemName.isBlank()) {
            messages.error(sender, "Give the item a name.");
            return;
        }
        messages.success(sender, "Named " + Messages.plain(itemName) + ".");
        messages.info(sender, "Use /yourplugin to see it.");
    }
}
```

2. Use these rules and signatures:

- `Messages.of(ChatColor color, String name)` gives the prefix `[name] ` in that color. `new Messages(prefix)` takes your own prefix.
- `info` (gray), `success` (green), `error` (red): each takes `(CommandSender sender, String message)`.
- `Messages.plain(String value)` strips colors, including `&` codes, and returns `unknown` for null or empty. Use it for every value a player or an item chose, so it cannot imitate your messages.
- Send from the thread that owns the sender. From a future, schedule back first.

## Verification

1. Call `named(player, "&cSword")`. The player reads `[YourPlugin] Named Sword.` with no red name.
