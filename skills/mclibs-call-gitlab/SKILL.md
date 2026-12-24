---
name: mclibs-call-gitlab
description: Lets another plugin read releases, tags, files and repositories from GitLab with MCLibs, without blocking the server. Use it when your plugin checks for updates or downloads something from GitLab.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Call GitLab

Read GitLab with the client that MCLibs ships.

## When to Use

- Your plugin checks for a newer version on GitLab.
- Your plugin reads a release, a file or a search result from GitLab.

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
    compileOnly 'io.github.mcengine:plugin-libs-common:0.3.0'
    compileOnly 'com.google.code.gson:gson:2.14.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.common.MCLibsProvider;
import io.github.mcengine.mclibs.common.git.GitHost;
import io.github.mcengine.mclibs.common.git.GitLabHost;
import io.github.mcengine.mclibs.common.git.GitRelease;
import io.github.mcengine.mclibs.common.http.JdkHttpTransport;

import java.time.Duration;
import java.util.logging.Logger;

/** Create one in onEnable and close it in onDisable. */
public final class GitLabReleases implements AutoCloseable {

    private final JdkHttpTransport transport = MCLibsProvider.httpTransport(Duration.ofSeconds(10));
    private final GitHost host;
    private final Logger logger;

    /** @param token the access token, or null for public projects only */
    public GitLabReleases(String token, Logger logger) {
        this.host = MCLibsProvider.gitLab(transport, GitLabHost.DEFAULT_BASE_URL, token, "YourPlugin");
        this.logger = logger;
    }

    public void checkUpdate(String installed) {
        host.hasNewerTag("example-group/example-plugin", installed).whenComplete((newer, error) -> {
            if (error != null) {
                logger.warning("Update check failed: " + MCLibsProvider.errorText(error));
            } else {
                logger.info(newer ? "An update is out." : "Up to date.");
            }
        });
    }

    public void logLatestRelease() {
        host.latestRelease("example-group/example-plugin").thenAccept(found -> logger.info(
                found.map(GitRelease::tag).orElse("No release.")));
    }

    @Override
    public void close() {
        transport.close();
    }
}
```

2. Use these rules and signatures:

Functions of `GitHost`. A project is the full path of the repository, such as `example-group/example-plugin`.

| Function | The future holds |
|---|---|
| `search(String query, int limit)` | `List<GitRepository>`, at most 100 |
| `latestRelease(String project)` | `Optional<GitRelease>` |
| `release(String project, String tag)` | `Optional<GitRelease>` |
| `tags(String project)` | `List<GitTag>`, empty when the project does not exist |
| `latestTag(String project)` | `Optional<GitTag>`: the highest version, not the newest date |
| `hasNewerTag(String project, String version)` | `Boolean` |
| `file(String project, String ref, String path)` | `Optional<String>` with the text of the file |
| `readme(String project, String ref)` | `Optional<String>` |
| `download(String url)` | `HttpResult`: `int status()`, `byte[] body()`, `String text()` |
| `rateLimit()` | `GitRateLimit(long limit, long remaining, Instant reset)` |

Records, in `io.github.mcengine.mclibs.common.git`:

- `GitRepository(String path, String name, String owner, String description, String url, long stars)`
- `GitRelease(String name, String tag, String body, String publishedAt, List<GitAsset> assets)`
- `GitAsset(String name, String url, long size)`
- `GitTag(String name, String sha)`

Rules:

- No function blocks. Call them on any thread.
- A future completes off the game threads. Schedule back before you touch Bukkit. On Folia use the scheduler of the entity.
- What does not exist is an empty result. Any other refusal fails the future with `io.github.mcengine.mclibs.common.http.HttpStatusException`, which has `result()`. An unreadable answer fails it with `IllegalArgumentException`.
- The token goes only to the API address, never to another host that an answer links to. Never log it.

## Verification

1. Call `checkUpdate("0.0.1")` for a public project with a higher tag. The log says `An update is out.`
2. Call it with a project that does not exist. The log says `Up to date.`, because it has no tags.
