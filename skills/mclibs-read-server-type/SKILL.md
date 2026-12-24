---
name: mclibs-read-server-type
description: Lets another plugin ask whether the server is Spigot, Paper or Folia with MCLibs. Use it when your plugin shows or sends the name of the server software, or offers something only one of them has.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Read the Server Type

Ask which server software runs, without looking for its classes yourself.

## When to Use

- Your plugin shows, logs or sends the name of the server software.
- A feature works on one of the three only.
- Do not use it to choose a thread: the scheduler of MCLibs already works on all three.

## Prerequisites

- Java 25. MCLibs 0.6.0 or newer is a server plugin that must be installed beside yours.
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

import io.github.mcengine.mclibs.bukkit.server.ServerType;

public final class ServerNames {

    public String name() {
        return ServerType.current().displayName();
    }

    public boolean hasPaperClasses() {
        return ServerType.current() != ServerType.SPIGOT;
    }
}
```

2. Use these rules and signatures:

- `ServerType.current()` gives `SPIGOT`, `PAPER` or `FOLIA`. It never changes while the server runs and may be called on any thread.
- `displayName()` gives `Spigot`, `Paper` or `Folia`.
- A fork counts as what it is built on: Purpur is `PAPER`.
- Folia is built on Paper, so it has the classes of Paper too.

## Verification

1. `name()` is `Paper` on Paper, `Folia` on Folia and `Spigot` on Spigot.
