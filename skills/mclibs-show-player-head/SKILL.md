---
name: mclibs-show-player-head
description: Lets another plugin make a player head item from a Base64 texture value, and read the texture of a head, with MCLibs. Use it when your plugin shows custom heads in menus or items.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Show a Head With a Texture

Put a skin texture on a player head and read it back.

## When to Use

- Your menu or item shows a custom head.
- You store the texture of a head.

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
    compileOnly 'io.github.mcengine:mclibs-bukkit:0.11.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.bukkit.item.SkullTextures;
import io.github.mcengine.mclibs.common.MCLibsProvider;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.net.URL;
import java.util.Optional;

public final class Heads {

    public ItemStack head(String base64) {
        return SkullTextures.createHead(base64);
    }

    public boolean retexture(SkullMeta meta, String base64) {
        return SkullTextures.apply(meta, base64);
    }

    public Optional<String> textureOf(SkullMeta meta) {
        return SkullTextures.read(meta);
    }

    /** Turns a skin address into a texture value to store. */
    public String textureFor(URL skin) {
        return MCLibsProvider.skinTexture(skin);
    }

    public Optional<URL> addressOf(String base64) {
        return MCLibsProvider.skinUrl(base64);
    }
}
```

2. Use these rules and signatures:

- A texture value is Base64 of a JSON object that names the skin address, as head websites show it.
- `SkullTextures.createHead(String)` returns a plain head when the value is not a texture.
- `SkullTextures.apply(SkullMeta, String)` returns `false` and leaves the meta unchanged then. Call `item.setItemMeta(meta)` after `true`.
- The server accepts only skins hosted by Mojang (`textures.minecraft.net`).
- Two heads made from the same texture are equal and stack.
- `SkullTextures.read(SkullMeta)` is empty for a head without a skin.
- `MCLibsProvider.skinUrl(String)` and `skinTexture(URL)` work without a server.
- Change items and inventories only on the thread that owns them.

## Verification

1. Give a player `head(value)` with a real texture value. The head shows the skin.
2. `addressOf("abc")` is empty.
