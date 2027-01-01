---
name: Module Layout
description: The modules and packages of MCLibs and what each may depend on.
tags:
  - agents/domain
source-paths:
  - api/
  - common/
  - bukkit/
updated: 2026-12-26
---

# Module Layout

Three modules under the package root `io.github.mcengine.mclibs`. Dependencies point one way: `api` <- `common` <- `bukkit`.

| Module | Packages | May import |
|--------|----------|------------|
| `api` | `api.account`, `api.agent`, `api.access`, `api.git`, `api.disk` | The JDK only |
| `common` | `common` (`MCLibsProvider` and `MCLibsGitProvider` only), `common.sql`, `common.central`, `common.central.auth`, `common.central.config`, `common.http`, `common.json`, `common.version`, `common.git`, `common.git.github`, `common.git.gitlab`, `common.discord`, `common.agent`, `common.account`, `common.disk`, `common.settings`, `common.text` | `api`, Gson, BouncyCastle (`common.central.auth` only) |
| `bukkit` | `bukkit` (`MCLibsPlugin` only), `bukkit.scheduler`, `bukkit.agent`, `bukkit.item`, `bukkit.message`, `bukkit.config`, `bukkit.settings`, `bukkit.server`, `bukkit.version`, `bukkit.world` | `common`, `api`, Spigot API, Folia API (`FoliaPlatformScheduler` only) |

## API File

`common/src/main/java/io/github/mcengine/mclibs/common/MCLibsProvider.java` is the one entry point to the services of `common`, except GitHub, GitLab and version checks, whose entry is `MCLibsGitProvider.java` beside it. Each static function makes one delegating call. The work stays in the class it calls. See [[0004-one-api-file]] and [[0006-git-provider-and-version-check]].

## Clients

- `common.http` is the base: `HttpTransport` is the seam tests replace, `JdkHttpTransport` the real one, `RestClient` adds the base URL, status handling and JSON.
- `api.git` has one contract, `GitHost`, and its records. `RestGitHost` in `common.git` holds what GitHub and GitLab share; `GitHubHost` and `GitLabHost`, each in its own package, name the paths and convert the documents. `VersionTags` reads versions from tags.
- `common.discord` splits a send into `QueuedDiscordApi` (queue and thread), `DiscordDelivery` (attempts and waits), `DiscordRetryPolicy` (decisions) and `DiscordRequests` (address, headers, JSON).
- Every request ends: `HttpDeadline` limits the whole answer, because the timeout of a JDK request stops at the headers. Answers have a size limit too.
- `CentralHttpClient` refuses an address `CentralUrlPolicy` refuses, signs with `CentralCredentials`, and repeats a 429 twice.
- A token goes only to its own API: `RestClient` checks the address, and `JdkHttpTransport` drops the headers on a redirect to another host.

## Version Check

`PluginVersions.enable` in `bukkit.version` is the one call each plugin makes. `VersionCommand` wraps the command's executor and completer and takes only the exact input `version check`. `VersionReporter` reads the version and `website` from `plugin.yml`, runs the check off the game threads and words the result. A system property keeps the check at start to once per JVM.

## Settings

- `PluginSettings` merges, from weak to strong: the defaults the plugin declares in code, the shared database of MCLibs, the stored values, `local:` in the `config.yml` of MCLibs. See [[0008-settings-in-the-database]].
- MCLibs loads its own settings, `SharedAgentDefaults`, without clearing its `config.yml`: the AI key and models of every plugin, read by `AgentsConfig`. See [[0014-defaults-in-code-and-shared-models]].
- `SettingsHome` opens the store and the key once, in `SettingsStartup`. `SettingsStore` has three implementations in `common.settings`: SQL, MongoDB and central.
- `PluginSettings.set` counts after a restart. `change` also updates `getConfig()` and saves off the game thread through the one queue `SettingWrites`, which MCLibs empties when it stops. `remove` stores JSON `null` over a default.
- `SettingsCommand` and `SettingsTools` share `SettingsView` (show) and `SettingEdits` (change, ask for a secret).
- `LocalData` is a second SQLite database, `local.db`, for what belongs to one server. See [[0011-no-files-in-the-plugins]].
- `PlatformTokens` holds the tokens of GitHub, GitLab and other platforms for every plugin, `TokenCommand` sets them. See [[0012-platform-tokens]].
- `CommandGroup` puts one group of subcommands, such as `files` and `token`, before the rest of `/mclibs`.
- `SettingValues.isSecret` decides what a credential is, by name. A new kind of credential name must be added there, or it is stored in plain text and shown to the AI.

## Event and Audit Log

`api.log` holds the records, `common.log` the engine (`PluginLog`, `StorageObserver`, `LogWriter` and three `LogStore`s), `bukkit.log` what meets the server. `PluginLogs` is the entry point and `LogStartup` opens and closes it. See [[0013-event-and-audit-log]]. The store tests run on another database when `MCLIBS_TEST_POSTGRES`, `_MYSQL`, `_MARIADB`, `_MONGO` or `_CENTRAL` (address, space, key) is set.

## Disk Access

`api.disk` is the contract. `PluginFolder` in `common.disk` is the one place that decides whether a path stays inside a folder, also behind a link. MCAgents finds the plugin that asks, opens its `PluginFolder` and registers this with the services manager. `StoredFolder` in `common.disk` is the same contract over the texts of a `LocalStore`, and `LocalData.files` opens it for a plugin. `FileTools` in `bukkit.agent` are the AI tools on top of that. See [[0011-no-files-in-the-plugins]].

## Ask and Chat

`AgentCommands.enable` wraps a command in `AgentCommand`. It must run after the command has its executor and after `PluginVersions.enable`. See [[0009-ask-and-chat-for-every-plugin]].

## Account Names

`AccountNameTable` holds the SQL of the `account_names` table for all three dialects, `CentralAccountNames` the routes of the central server, and `AccountLookup` the messages for people. See [[0010-unique-account-names]].

## Stored Items

`bukkit.item.StoredItems` is the one codec for items in a database. It reads with a class filter: the stream classes Bukkit writes, and `ConfigurationSerializable` types, because Java checks the rebuilt item too.

## Worlds

`bukkit.world` holds what MCMultiverse and MCRealm share to unload worlds: `IdleWorlds` looks for empty worlds on a timer, because a timer also sees a world nobody ever entered, and `LastPlace` keeps where a player left. Loading, saving and access stay in those plugins.

## Rules

- `api` holds interfaces, records and enums. Logic in it is limited to validating and normalizing its own values.
- BouncyCastle is `compileOnly` in `common/build.gradle` and a `libraries` entry in `bukkit/src/main/resources/plugin.yml`. Change both versions together.
- The other `libraries` entries are for dependent plugins, see [[0005-runtime-libraries-in-mclibs]].
- Only `FoliaPlatformScheduler` may use a Paper or Folia call. `bukkit` compiles against the Folia API for it, and the `compileSpigot` task in `bukkit/build.gradle`, part of `check`, compiles every other class against Spigot. See [[0007-server-jar-in-bukkit]].
- `bukkit` holds `plugin.yml` and builds the server jar, `build/libs/MCLibs-{version}.jar`.
- `common/src/main/resources/schema/accounts/` holds the only copy of the shared `accounts` table. It must stay byte for byte what installed databases already have.
