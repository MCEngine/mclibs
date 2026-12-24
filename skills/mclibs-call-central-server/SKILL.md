---
name: mclibs-call-central-server
description: Lets another plugin read and write JSON on a MCEngine central server with MCLibs, from the address and key in config.yml or the environment. Use it when your plugin stores data on the central server.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Call the MCEngine Central Server

Call your routes of the central server without blocking.

## When to Use

- Your plugin keeps data on a central server that serves your plugin's routes.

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
    compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.6.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import com.google.gson.JsonObject;

import io.github.mcengine.mclibs.bukkit.config.CentralSettings;
import io.github.mcengine.mclibs.common.MCLibsProvider;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.central.config.CentralEndpoint;

import org.bukkit.configuration.file.FileConfiguration;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/** Create with open, and close in onDisable. */
public final class Central implements AutoCloseable {

    private final CentralHttpClient client;

    private Central(CentralHttpClient client) {
        this.client = client;
    }

    /** @return empty, with the reason logged by the caller, when the settings are unusable */
    public static Optional<Central> open(FileConfiguration config) {
        CentralEndpoint endpoint = CentralSettings.read(config.getConfigurationSection("central"), System::getenv);
        if (MCLibsProvider.centralUrlProblem(endpoint.url()).isPresent() || endpoint.apiKey().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Central(MCLibsProvider.centralClient(
                endpoint.url(), endpoint.apiKey(), Duration.ofSeconds(endpoint.timeoutSeconds()))));
    }

    public CompletableFuture<String> readName(String id) {
        return client.read("/api/yourplugin/names/" + id, "",
                json -> json.getAsJsonObject().get("name").getAsString());
    }

    public CompletableFuture<Void> writeName(String id, String name) {
        JsonObject body = new JsonObject();
        body.addProperty("name", name);
        return client.write("PUT", "/api/yourplugin/names/" + id, body);
    }

    @Override
    public void close() {
        client.close();
    }
}
```

2. Use these rules and signatures:

The `config.yml` block that `CentralSettings.read` understands. A blank value is read from the environment variable of the same name. The timeout defaults to 10 seconds.

```yaml
central:
  MCCENTRAL_SERVER_URL: ""
  MCCENTRAL_SERVER_API_KEY: ""
  timeout_seconds: 10
```

Signatures:

- `CentralSettings.read(ConfigurationSection central, Function<String, String> env)` returns `CentralEndpoint(String url, String apiKey, int timeoutSeconds)`.
- `MCLibsProvider.centralSetting(String configValue, String envName, Function<String, String> env)` picks one setting the same way.
- `MCLibsProvider.centralUrlProblem(String url)` returns the reason to refuse an address. Only `https` passes, and `http` to this machine.
- `MCLibsProvider.centralClient(String baseUrl, String token, Duration timeout)` throws `IllegalArgumentException` for an address that `centralUrlProblem` refuses. An issued `mcc_` key signs each request with ML-DSA-65 and never leaves the server. Any other key is sent as a bearer token.
- `CentralHttpClient`: `send(String method, String path, JsonObject body)` returns every answer; `write(method, path, body)` fails on a non-2xx status; `read(String path, T missing, Function<JsonElement, T> parser)` answers `missing` on 404; `checkHealth()` calls `/health`; `close()`. A busy answer (429) is tried again twice.
- A refused call fails with `io.github.mcengine.mclibs.common.central.CentralServerException`, which has `int status()`.

Signed requests: `MCLibsProvider.centralCredential(String apiKey)` returns a `CentralCredential` whose `authorization(String method, String pathAndQuery, String bodySha256Hex)` gives the `Authorization` header for your own HTTP request. `CentralHttpClient` already does this. Hash the body with `MCLibsProvider.sha256Hex(byte[])`.

No function blocks. Futures complete off the game threads; schedule back before you touch Bukkit. Never log the key.

## Verification

1. Set both values and call `writeName` then `readName`. The name comes back.
2. Set the address to `http://example.com`. `open` returns empty.
