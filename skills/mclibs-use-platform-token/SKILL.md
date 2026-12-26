---
name: mclibs-use-platform-token
description: Lets another plugin use the GitHub, GitLab, Modrinth or other platform token that the server owner set once for all plugins with /mclibs token. Use it when your plugin calls a platform that needs a login or has a rate limit.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-26"
---

# Use the Token of a Platform

The server owner sets a token once in MCLibs, and every plugin finds it there. Your plugin needs no setting for it.

## When to Use

- Your plugin calls GitHub, GitLab, Modrinth, Hangar or another platform with a token.
- Not for a password of your own plugin: that is a secret setting of your plugin.

## Prerequisites

- Java 25. MCLibs 0.13.0 or newer is a server plugin that must be installed beside yours.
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
    compileOnly 'io.github.mcengine:mclibs-bukkit:0.13.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Ask for the token of a platform and a project, off the game threads, because it may read the database:

```java
import io.github.mcengine.mclibs.bukkit.settings.PlatformTokens;

import java.util.Optional;

getServer().getScheduler().runTaskAsynchronously(this, () -> {
    Optional<String> token = PlatformTokens.find("github", "ExampleOrg/example-plugin");
    getLogger().info(token.isPresent() ? "A token is set." : "No token, public projects only.");
});
```

On Folia use its async scheduler instead.

2. Tell the server owner how to set it. MCLibs asks for the token after the command:

```
/mclibs token set github global
/mclibs token set github ExampleOrg/example-plugin
/mclibs token set modrinth AANobbMI
```

Rules:

- The token of the project comes first, then the one of the type `global`. A blank project gives the `global` one.
- A platform is one word in any case, such as `github`, `gitlab`, `modrinth` or `hangar`. You may use a name of your own for another platform.
- Ask again for each request. MCLibs keeps the tokens in memory, so this is fast, and a changed token counts within a minute.
- Send a token only to its own platform. Never log it, show it, or give it to an AI.
- `find` throws a `RuntimeException` when the database cannot be reached.

## Verification

1. Start the server with the code of step 1. The log says `No token, public projects only.`
2. Run `/mclibs token set github global` as an operator, type a token, and restart. The log says `A token is set.`
