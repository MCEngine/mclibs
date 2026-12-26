---
name: mclibs-send-discord-message
description: Lets another plugin send messages to a Discord channel through a webhook or a bot with MCLibs, in the background. Use it when your plugin reports events to Discord.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Send a Discord Message

Send a message to one Discord channel without waiting for the network.

## When to Use

- Your plugin reports server events to a Discord channel.

## Prerequisites

- Java 25. MCLibs is a server plugin that must be installed beside yours.
- `plugin.yml` of your plugin:

```yaml
depend: [MCLibs]
```

- `build.gradle`. GitHub Packages needs a login: the environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`). Your project already compiles against the Spigot, Paper or Folia API. The server provides Gson; it is needed to compile. `mclibs-common` brings `mclibs-api` with it.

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
    compileOnly 'io.github.mcengine:mclibs-common:0.10.0'
    compileOnly 'com.google.code.gson:gson:2.15.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.common.MCLibsProvider;
import io.github.mcengine.mclibs.common.discord.DiscordApi;
import io.github.mcengine.mclibs.common.discord.DiscordCredential;
import io.github.mcengine.mclibs.common.discord.DiscordMessage;

import java.util.logging.Logger;

/** Create one in onEnable and close it in onDisable. */
public final class Announcer implements AutoCloseable {

    private final DiscordApi discord;
    private final Logger logger;

    public Announcer(String webhookId, String webhookToken, Logger logger) {
        this.discord = MCLibsProvider.discord(new DiscordCredential.Webhook(webhookId, webhookToken), logger);
        this.logger = logger;
    }

    public void announce(String text) {
        if (text.isBlank() || text.length() > DiscordMessage.MAX_CONTENT_LENGTH) {
            return;
        }
        discord.send(DiscordMessage.builder(text).username("Server").build())
                .thenAccept(result -> {
                    if (!result.isSent()) {
                        logger.warning("Discord: " + result.status() + " " + result.detail());
                    }
                });
    }

    @Override
    public void close() {
        discord.close();
    }
}
```

2. Use these rules and signatures:

Signatures:

- `MCLibsProvider.discord(DiscordCredential credential, Logger logger)`
- `MCLibsProvider.discord(DiscordCredential credential, DiscordConfig config, Logger logger)`
- `DiscordApi`: `CompletableFuture<DiscordSendResult> send(DiscordMessage message)`, `sendMessage(String content)`, `long droppedCount()`, `void close()`

Types, in `io.github.mcengine.mclibs.common.discord`:

- `DiscordCredential.Webhook(String id, String token)`: the two last parts of the webhook address. The id is digits.
- `DiscordCredential.Bot(String token, String channelId)`: a bot and its channel. The channel id is digits.
- `DiscordMessage.of(String content)` or `DiscordMessage.builder(content)` with `username`, `avatarUrl`, `allowedMentions`, `tts`, `build()`. At most 2000 characters.
- `AllowedMentions.none()` is the default. Allow mentions with `AllowedMentions.of(AllowedMentions.Kind...)`.
- `DiscordSendResult(Status status, int httpStatus, String detail)`; `Status` is `SENT`, `DROPPED` or `FAILED`.
- `DiscordConfig.defaults()` with `withBaseUri`, `withQueueCapacity`, `withMaxAttempts`, `withInitialBackoff`.

Rules:

- `send` queues and returns, so it is safe on a game thread. The future never fails and completes on the sending thread.
- A full queue drops the oldest message, which reports `DROPPED`. Rate limits are waited out.
- `send` after `close` throws `IllegalStateException`.
- A wrong id or a blank token or content throws `IllegalArgumentException`.
- Never write the token into code, logs or a public file. Keep it as a setting named `token`, which MCLibs stores encrypted.

## Verification

1. Call `announce("Hello")` with a real webhook. The channel shows `Hello`.
2. Call it with a wrong token. The log has one `FAILED` line without the token.
