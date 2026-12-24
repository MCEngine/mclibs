---
name: mclibs-register-ai-tool
description: Lets another plugin offer one of its functions to the AI agents of the server as an AgentTool of MCLibs. Use it when the AI should be able to read or change something in your plugin.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Register a Tool for the AI

Write one tool and hand it to the AI provider, which is the MCAgents plugin.

## When to Use

- The AI should call a function of your plugin.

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

Also add `softdepend: [MCAgents]` beside `depend: [MCLibs]` in `plugin.yml`.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.common.MCLibsProvider;

import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Call RepeatTool.register(this) once in onEnable. */
public final class RepeatTool implements AgentTool {

    public static void register(Plugin plugin) {
        AgentServices.register(plugin, List.of(new RepeatTool()));
    }

    @Override
    public String getName() {
        return "yourplugin_repeat";
    }

    @Override
    public String getDescription() {
        return "Repeats a word a number of times.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\":\"object\",\"properties\":{\"word\":{\"type\":\"string\"},"
                + "\"times\":{\"type\":\"integer\"}},\"required\":[\"word\"]}";
    }

    @Override
    public List<String> getCategories() {
        return List.of("yourplugin");
    }

    @Override
    public String getPermission() {
        return "yourplugin.tool.repeat";
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        String word = MCLibsProvider.textArgument(arguments, "word");
        int times = MCLibsProvider.integerArgument(arguments, "times", 1, 1, 10);
        return CompletableFuture.completedFuture((word + " ").repeat(times).strip());
    }
}
```

2. Use these rules and signatures:

- `AgentTool` methods: `getName()` unique snake_case, `getDescription()` for the model, `getParametersJsonSchema()`, `getCategories()`, `getPermission()`, `execute(Map<String, Object> arguments, ToolCaller caller)`.
- Override `needsConfirmation()` with `true` when the tool installs, deletes or changes something that matters. The AI reads text that players wrote, so a person must confirm such a call.
- `AgentServices.register(Plugin plugin, List<? extends AgentTool> tools)` returns `false` and logs one line when there is no AI provider. Your plugin carries on.
- To describe a category to the model: `AgentServices.find(plugin).ifPresent(a -> a.registerCategory("yourplugin", "What these tools do"))`. A tool with the same name replaces the older one.
- A player needs the permission node before the AI may run the tool for them. Operators pass and the server is never restricted. Declare the node in your `plugin.yml`.
- `execute` may run on any thread. Schedule to the game thread before you touch Bukkit, and complete the future afterwards.
- `ToolCaller`: `accountType()`, `accountUuid()`, `isPlayer()`, `isServer()`, `playerUuid()` as `Optional<UUID>`. Act for the caller, not for a name the model sends.
- Models send numbers as text and leave arguments out. `MCLibsProvider.textArgument(arguments, name)` returns `""` when missing; `integerArgument(arguments, name, fallback, min, max)` stays inside the limits.

## Verification

1. With MCAgents, start the server. The log says `Registered 1 AI tools with MCAgents: yourplugin_repeat`.
2. Without MCAgents the log says no AI tools were registered.
