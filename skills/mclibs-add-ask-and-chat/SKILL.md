---
name: mclibs-add-ask-and-chat
description: Adds ask and chat subcommands to the command of a plugin, where the AI gets only the tools of that plugin. Use it when players or administrators should talk to an AI about your plugin without sending it the tools of every other one.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-26"
---

# Add Ask and Chat to a Command

Give your command `/example ask <text>` for one question and `/example chat [text]` for a conversation.

## When to Use

- Your plugin registers AI tools, or keeps its settings with MCLibs, and people should use them from its command.

The answers come from MCAgentsChat. Without it both subcommands only say that it is missing.

## Prerequisites

- Java 25. MCLibs 0.9.0 or newer is a server plugin that must be installed beside yours.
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
    compileOnly 'io.github.mcengine:mclibs-bukkit:0.13.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Declare the command and three nodes in `plugin.yml`. When the command has a `permission:` of its own, players need it for `ask` too:

```yaml
commands:
  example:
    description: The command of your plugin.
    usage: /example <ask|chat>
softdepend: [MCAgents, MCAgentsChat]
permissions:
  example.command.ask:
    description: Ask the AI about this plugin.
    default: true
  example.command.chat:
    description: Talk to the AI about this plugin.
    default: true
  example.command.settings:
    description: Let the AI read and change the settings of this plugin for you.
    default: op
  example.command.files:
    description: Let the AI read and change the text files of this plugin for you.
    default: op
```

2. Call this in `onEnable`, after the command has its executor and tab completer:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.bukkit.agent.AgentCommands;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.common.agent.FunctionTool;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class YourPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        AgentServices.register(this, List.of(new FunctionTool("example_arena_count", "Tells how many arenas are open.",
                "{\"type\":\"object\",\"properties\":{}}", "example", "example.tool.example_arena_count", false,
                (arguments, caller) -> CompletableFuture.completedFuture("3"))));
        AgentCommands.enable(this, "example", "example.command");
    }
}
```

3. Follow these rules:

- `AgentCommands.enable(JavaPlugin plugin, String command, String permission)`: the nodes are the permission text with `.ask`, `.chat`, `.settings` and `.files` behind it.
- The AI gets the tools you gave to `AgentServices.register`, and the settings tools when you called `PluginSettings.load` before, and two tools for the text files of your plugin, which are in the database of MCLibs and not on the disk. A tool the player has no permission for is not sent.
- Declare the node of each tool in `plugin.yml`. A node that is not declared belongs to operators.
- Each person can have one open message. The next one is refused until the answer is there.

## Verification

1. With MCAgents and MCAgentsChat installed, `/example ask how many arenas are open?` answers with 3.
2. `/example chat hello` starts a conversation, and `exit` in the chat ends it.
3. Without MCAgentsChat, `/example ask hello` says that the server does not run it.
