---
name: mclibs-read-rest-api
description: Lets another plugin read JSON and files from a REST API with the HTTP client of MCLibs, which keeps the token on the API's own address. Use it when your plugin calls a web API that is not GitHub, GitLab, Discord or the central server.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Read a REST API

Call a REST API without blocking.

## When to Use

- Your plugin calls a web API. For GitHub, GitLab, Discord or the central server, use their clients.

## Prerequisites

- Java 25. MCLibs is a server plugin that must be installed beside yours.
- `plugin.yml` of your plugin:

```yaml
depend: [MCLibs]
```

- `build.gradle`. GitHub Packages needs a login: the environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`). Your project already compiles against the Spigot, Paper or Folia API. The server provides Gson; it is needed to compile. `plugin-libs-common` brings `plugin-libs-api` with it.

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
    compileOnly 'io.github.mcengine:plugin-libs-common:0.5.1'
    compileOnly 'com.google.code.gson:gson:2.15.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.common.MCLibsProvider;
import io.github.mcengine.mclibs.common.http.JdkHttpTransport;
import io.github.mcengine.mclibs.common.http.RestClient;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/** Create one in onEnable and close it in onDisable. */
public final class Weather implements AutoCloseable {

    private final JdkHttpTransport transport = MCLibsProvider.httpTransport(Duration.ofSeconds(10));
    private final RestClient api;

    public Weather(String token) {
        this.api = MCLibsProvider.restClient(transport, "https://api.example.com", "YourPlugin",
                () -> Map.of("Authorization", "Bearer " + token));
    }

    /** @return the summary, or empty when the city is unknown */
    public CompletableFuture<Optional<String>> summary(String city) {
        return RestClient.optional(api.getJson("/weather/" + RestClient.encode(city))
                .thenApply(json -> json.get("summary").text()));
    }

    @Override
    public void close() {
        transport.close();
    }
}
```

2. Use these rules and signatures:

- `MCLibsProvider.httpTransport(Duration timeout)` follows redirects of `GET`, never from HTTPS to HTTP, and drops headers that could hold a token on another host.
- `MCLibsProvider.httpTransport(Duration connectTimeout, Duration requestTimeout, boolean followRedirects)` sets both times. Both return `JdkHttpTransport`, which you close.
- `MCLibsProvider.restClient(HttpTransport transport, String baseUrl, String userAgent, Supplier<Map<String, String>> apiHeaders)`.
- `RestClient`: `getJson(String pathAndQuery)` returns a `JsonNode`; `uri(String)`; `get(URI, String accept)` and `post(String pathAndQuery, String accept)` return `HttpResult` (`status()`, `text()`, `body()`, `header(name)`); static `encode(String)`; static `optional(future)` turns a 404 into empty.
- Non-2xx fails with `HttpStatusException`, unreadable JSON with `IllegalArgumentException`, both maybe wrapped in `CompletionException`. `MCLibsProvider.errorText(error)` gives the root message.
- To send a body, use `transport.send(HttpCall.post(URI, Map<String, String> headers, String body))`. It returns every status.
- No call blocks. Futures complete off the game threads; schedule back before you touch Bukkit.

## Verification

1. Point the client at an API you control. `summary` returns its value.
2. Ask for an unknown city that answers 404. The result is empty.
