---
name: mclibs-read-agent-settings
description: Lets another plugin read its own agents block in config.yml, with a key and a model per kind of AI work, the way MCEngine plugins do. Use it when your plugin lets the administrator choose the AI model or key.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Read the Agent Settings of a Plugin

Read the `agents` block and resolve what it means on this server.

## When to Use

- Your plugin has its own AI key or model setting.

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
    compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.4.0'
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

    /** @return the text model, blank when neither your config nor the AI provider names one */
    public String textModel() {
        AgentsSettings settings = AgentsConfig.read(plugin.getConfig());
        Optional<AgentService> service = AgentServices.find(plugin);
        return settings.resolveModel(Modality.TEXT, service);
    }
}
```

2. Use these rules and signatures:

The block in `config.yml`. A key that is missing means `global`: use what the AI provider is configured with.

```yaml
agents:
  token: global
  text: global
```

- Model keys: `text`, `image`, `video`, `speech`, `decisions`, `embeddings`, `rerank`, `transcription`, `audio`. They are `Modality.key()`.
- `AgentsConfig.read(ConfigurationSection root)` returns `AgentsSettings(String token, Map<Modality, String> models)`. Pass the root of `config.yml`.
- `model(Modality)`, `globalModel(Modality)`, `globalToken()`.
- `resolveModel(Modality, Optional<AgentService>)` and `resolveToken(Optional<AgentService>)` return the value to use, blank when `global` and there is no provider.
- Configured model names are lower-cased. `toString()` hides the key. Never log the key.

## Verification

1. With `text: global` and no MCAgents, `textModel` returns a blank string.
2. Set `text: Vendor/Model`. It returns `vendor/model`.
