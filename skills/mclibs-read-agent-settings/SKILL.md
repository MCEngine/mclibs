---
name: mclibs-read-agent-settings
description: Lets another plugin read the AI key and the model for each kind of AI work that all MCEngine plugins share. Use it when your plugin asks an AI and needs the model or key the server owner chose.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2027-01-01"
---

# Read the Agent Settings of a Plugin

Read the shared AI settings and resolve what they mean on this server.

## When to Use

- Your plugin asks an AI. Do not add a key or model setting of your own.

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

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.AgentsSettings;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.agent.AgentsConfig;

import org.bukkit.plugin.java.JavaPlugin;

import java.util.Optional;

public final class Models {

    private final JavaPlugin plugin;

    public Models(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** @return the text model, blank when neither the server owner nor the AI provider names one */
    public String textModel() {
        AgentsSettings settings = AgentsConfig.shared();
        Optional<AgentService> service = AgentServices.find(plugin);
        return settings.resolveModel(Modality.TEXT, service);
    }
}
```

2. Use these rules and signatures:

The server owner sets the key and the models once, as settings of MCLibs, for example `/mclibs settings set MCLibs agents.text openrouter/free`. A key that is not set is `global`: use what the AI provider is configured with.

- Model keys: `text`, `image`, `video`, `speech`, `decisions`, `embeddings`, `rerank`, `transcription`, `audio`. They are `Modality.key()`. The API key is `agents.token`.
- `AgentsConfig.shared()` returns `AgentsSettings(String token, Map<Modality, String> models)`. It reads the database, so call it in `onEnable`, not while the game runs.
- `AgentsConfig.access(Plugin)` returns `AgentAccess`, with `model(Modality)` and `token()` already resolved.
- `model(Modality)`, `globalModel(Modality)`, `globalToken()`.
- `resolveModel(Modality, Optional<AgentService>)` and `resolveToken(Optional<AgentService>)` return the value to use, blank when `global` and there is no provider.
- Model names are lower-cased, except a `provider:model` name. `toString()` hides the key. Never log the key.

## Verification

1. With `agents.text` at `global` and no MCAgents, `textModel` returns a blank string.
2. Run `/mclibs settings set MCLibs agents.text Vendor/Model` and restart. It returns `vendor/model`.
