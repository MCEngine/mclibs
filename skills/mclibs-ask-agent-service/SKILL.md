---
name: mclibs-ask-agent-service
description: Lets another plugin send a prompt to the AI provider of the server through the AgentService contract of MCLibs, and keep working without one. Use it when your plugin needs an answer from an AI model.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Ask the AI Agent Service

Send a prompt to the AI provider, which is the MCAgents plugin.

## When to Use

- Your plugin needs text from an AI model.
- To give the AI functions of your plugin, register tools instead.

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

Also add `softdepend: [MCAgents]` beside `depend: [MCLibs]` in `plugin.yml`. You never depend on MCAgents in `build.gradle`.

## Without MCAgents

`ask` returns empty. Your plugin must work without the answer.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.api.agent.AgentRequest;
import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.common.MCLibsProvider;

import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class Assistant {

    private final Plugin plugin;

    public Assistant(Plugin plugin) {
        this.plugin = plugin;
    }

    /** @return the answer, or empty without an AI provider, without a model or on an error */
    public CompletableFuture<Optional<String>> ask(UUID playerId, String prompt) {
        Optional<AgentService> found = AgentServices.find(plugin);
        if (found.isEmpty() || found.get().model(Modality.TEXT).isBlank()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        AgentService agents = found.get();
        AgentRequest request = AgentRequest
                .of(ToolCaller.player(playerId), agents.model(Modality.TEXT), prompt)
                .withTools(List.of());
        return agents.send(request)
                .thenApply(reply -> Optional.of(reply.content()))
                .exceptionally(error -> {
                    plugin.getLogger().warning("AI request failed: " + MCLibsProvider.errorText(error));
                    return Optional.empty();
                });
    }
}
```

2. Use these rules and signatures:

- `AgentServices.find(Plugin)` returns `Optional<AgentService>`. Look it up at every use: it is gone while MCAgents is missing, off or reloading.
- `AgentRequest.of(ToolCaller caller, String model, String prompt)`, then:
  - `withToken(String key)`: spend this key. Without it the caller's own key is spent.
  - `withHistory(List<ChatTurn>)`: earlier turns, oldest first. `ChatTurn(String role, String content)` with role `user` or `assistant`.
  - `withTools(List<? extends AgentTool>)`: exactly these tools. An empty list allows none. Without the call the provider may pick any tool the caller may use.
  - `withProgress(Consumer<String>)`: progress reports, on any thread.
  - `withFollowUps(FollowUps)`: messages added while the AI works. Keep the `FollowUps` and call `offer(message)`. It returns `false` when the AI takes none, so send the message after the answer. Needs MCLibs 0.10.0.
- `ToolCaller.player(UUID)` or `ToolCaller.SERVER`.
- `AgentService.send(request)` returns `CompletableFuture<AgentReply>` with `content()`, `promptTokens()`, `completionTokens()`, `totalTokens()`. It fails when the request cannot be answered.
- `AgentService.resolveCredential(caller)` returns a future of `Optional<AgentCredential>`: `model()` and `hasKey()`. The key itself is never handed out.
- `AgentService.log(ToolCaller caller, String model, String transcript, int totalTokens)` saves a finished conversation.
- `AgentService.url()` is the base address of the OpenRouter compatible API.
- A future completes off the game threads. Schedule back before you touch Bukkit; on Folia use the scheduler of the entity.

## Verification

1. With MCAgents and a model and key set, `ask` returns text.
2. Without MCAgents it returns empty and your plugin starts with no error.
