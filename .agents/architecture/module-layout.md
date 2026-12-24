---
name: Module Layout
description: The modules and packages of MCLibs and what each may depend on.
tags:
  - agents/domain
source-paths:
  - api/
  - common/
  - bukkit/
  - platforms/engine/
updated: 2026-12-24
---

# Module Layout

Four modules under the package root `io.github.mcengine.mclibs`. Dependencies point one way: `api` <- `common` <- `bukkit` <- `platforms/engine`.

| Module | Packages | May import |
|--------|----------|------------|
| `api` | `api.account`, `api.agent`, `api.access` | The JDK only |
| `common` | `common` (`MCLibsProvider` only), `common.sql`, `common.central`, `common.central.auth`, `common.central.config`, `common.http`, `common.json`, `common.version`, `common.git`, `common.discord`, `common.agent`, `common.text` | `api`, Gson, BouncyCastle (`common.central.auth` only) |
| `bukkit` | `bukkit.scheduler`, `bukkit.agent`, `bukkit.item`, `bukkit.message`, `bukkit.config` | `common`, `api`, Spigot API |
| `platforms/engine` | `engine` | Everything above, Folia API |

## API File

`common/src/main/java/io/github/mcengine/mclibs/common/MCLibsProvider.java` is the one entry point to the services of `common`. Each static function makes one delegating call. The work stays in the class it calls. See [[0004-one-api-file]].

## Clients

- `common.http` is the base: `HttpTransport` is the seam tests replace, `JdkHttpTransport` the real one, `RestClient` adds the base URL, status handling and JSON.
- `common.git` has one contract, `GitHost`. `RestGitHost` holds what GitHub and GitLab share; `GitHubHost` and `GitLabHost` name the paths and convert the documents.
- `common.discord` splits a send into `QueuedDiscordApi` (queue and thread), `DiscordDelivery` (attempts and waits), `DiscordRetryPolicy` (decisions) and `DiscordRequests` (address, headers, JSON).
- A token goes only to its own API: `RestClient` checks the address, and `JdkHttpTransport` drops the headers on a redirect to another host.

## Rules

- `api` holds interfaces, records and enums. Logic in it is limited to validating and normalizing its own values.
- BouncyCastle is `compileOnly` in `common/build.gradle` and a `libraries` entry in `platforms/engine/src/main/resources/plugin.yml`. Change both versions together.
- The other `libraries` entries are for dependent plugins, see [[0005-runtime-libraries-in-mclibs]].
- `bukkit` compiles against Spigot, not Paper, so a Paper or Folia call does not compile there. Put it in `platforms/engine`.
- `common/src/main/resources/schema/accounts/` holds the only copy of the shared `accounts` table. It must stay byte for byte what installed databases already have.
