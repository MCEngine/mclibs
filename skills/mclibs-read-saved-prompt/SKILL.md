---
name: mclibs-read-saved-prompt
description: Lets another plugin read the saved prompts of the server and of an account through the AI provider contract of MCLibs. Use it when your plugin runs prompts that administrators or players saved by name.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Read a Saved Prompt

Find a saved prompt by its name.

## When to Use

- Your plugin runs a prompt that someone saved under a name.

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
    compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.5.1'
}
```

- Never shade MCLibs into your jar.

Also add `softdepend: [MCAgents]` beside `depend: [MCLibs]` in `plugin.yml`.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.SavedPrompt;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;

import org.bukkit.plugin.Plugin;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class Prompts {

    private final Plugin plugin;

    public Prompts(Plugin plugin) {
        this.plugin = plugin;
    }

    /** @return the player's prompt with this id, else the server's, else empty */
    public CompletableFuture<Optional<SavedPrompt>> find(UUID playerId, String id) {
        Optional<AgentService> agents = AgentServices.find(plugin);
        if (agents.isEmpty()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        return agents.get().prompts().accountPrompt(ToolCaller.player(playerId), id)
                .thenApply(own -> own.or(() -> agents.get().prompts().serverPrompt(id)));
    }
}
```

2. Use these rules and signatures:

- `AgentService.prompts()` returns `PromptLibrary`:
  - `List<String> serverPromptIds()`
  - `Optional<SavedPrompt> serverPrompt(String id)`
  - `CompletableFuture<List<SavedPrompt>> accountPrompts(ToolCaller caller)`
  - `CompletableFuture<Optional<SavedPrompt>> accountPrompt(ToolCaller caller, String id)`
  - `boolean reload()` reads the server's prompts again.
- `SavedPrompt(String id, String prompt, List<String> tools)`. A non-empty `tools` names the only tools the prompt may use. Turn each name into a tool with `AgentService.tool(name)`, which returns `Optional<AgentTool>`, and pass them to `AgentRequest.withTools`.
- Futures complete off the game threads. Schedule back before you touch Bukkit.

## Verification

1. Save a server prompt in MCAgents. `find` with its id returns it.
2. Without MCAgents `find` returns empty.
