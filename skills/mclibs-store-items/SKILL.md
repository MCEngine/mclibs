---
name: mclibs-store-items
description: Lets another plugin turn an ItemStack array into text for a database and read it back safely with MCLibs. Use it when your plugin stores an inventory, a chest or single items.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Store Items in a Database

Write item slots as one text, and read them back without running foreign code.

## When to Use

- Your plugin keeps items in a database, a file or on a central server.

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
    compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.6.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.bukkit.item.StoredItems;

import org.bukkit.inventory.Inventory;

public final class ChestText {

    public static String write(Inventory chest) {
        return StoredItems.encode(chest.getContents());
    }

    public static void read(String stored, Inventory chest) {
        chest.setContents(StoredItems.decode(stored, chest.getSize()));
    }
}
```

2. Use these rules and signatures:

- `StoredItems.encode(ItemStack[] items)` returns compressed Base64 text. An empty slot is `null`.
- `StoredItems.decode(String contents, int maxSlots)` returns the slots, and an empty array for `null` or empty text. It throws `IllegalStateException` for text that is not stored items or has more slots. Do not overwrite the stored text after that.
- Reading creates only the classes an item needs, so a crafted text in a shared database cannot run code.
- Check the length of the text against your column before you empty the inventory. A page full of written books can be large.

## Verification

1. Fill a chest, call `write`, empty the chest and call `read`. Every item is back in its slot.
