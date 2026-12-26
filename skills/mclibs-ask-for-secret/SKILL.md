---
name: mclibs-ask-for-secret
description: Lets a plugin or an AI tool ask a person for a password, token or key in the chat, without any AI, log or other player seeing the answer. Use it when a tool needs a credential, because an AI must never receive one.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-26"
---

# Ask a Person for a Secret

Take a credential from a person while an AI only learns whether it worked.

## When to Use

- One of your AI tools needs a password, token or key from the person the AI works for.

A credential among the settings of your plugin needs no code: the settings tools of MCLibs ask for it.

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
    compileOnly 'io.github.mcengine:mclibs-bukkit:0.11.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Return a text without the secret from your tool:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.bukkit.settings.SecretQuestion;
import io.github.mcengine.mclibs.common.agent.FunctionTool;

import java.util.function.Consumer;

final class ShopKeyTool {

    static AgentTool create(Consumer<String> save) {
        return new FunctionTool("example_ask_shop_key",
                "Asks the person to type the key of the web shop, and saves it. You only learn whether it was saved.",
                "{\"type\":\"object\",\"properties\":{}}", "example", "example.tool.example_ask_shop_key", false,
                (arguments, caller) -> SecretQuestion.INSTANCE.ask(caller, "the key of the web shop")
                        .thenApply(answer -> answer.map(key -> {
                            save.accept(key);
                            return "Success: the key was saved.";
                        }).orElse("Failed: the person cancelled or did not answer.")));
    }
}
```

2. Follow these rules:

- `ask(ToolCaller caller, String what)` returns `CompletableFuture<Optional<String>>`. It is empty when the person typed `cancel`, left, or did not answer in 90 seconds.
- It fails when nobody is there, or when the same person still has an open question.
- The future completes away from the game threads, so you may write to a database in it.
- Never put the secret into the answer of the tool, a log or an error message.

## Verification

1. Let the AI call the tool. The person reads "Type the key of the web shop", and their next line shows up in no chat and no log.
2. The AI only gets "Success" or "Failed".
