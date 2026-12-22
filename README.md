# MCLibs

MCLibs is the code that MCEngine family plugins share, as one server plugin for SpigotMC,
PaperMC and Folia. Install it once and every plugin that needs it uses the same copy.

It adds no commands, has no configuration and stores nothing.

## Install

1. Download `MCLibs-{version}.jar` from the
   [releases](https://github.com/MCEngine/plugin-libs/releases).
2. Put it in the server's `plugins/` folder, beside the plugins that list `MCLibs` as a
   dependency.
3. Restart the server.

It needs Java 25. Plugins that depend on MCLibs do not load without it.

## What is in it

| Module | Contents |
|---|---|
| `api` | The account key, and the contract between plugins and the AI provider. |
| `common` | The shared `accounts` table, the central server client, and text helpers. |
| `bukkit` | One scheduler for Spigot, Paper and Folia, AI tool registration, player heads and chat messages. |

## Documentation

- [Use MCLibs in a plugin](wiki/guides/using-mclibs.md)
- [Build MCLibs](wiki/guides/building.md)
- [What each module offers](wiki/information/modules.md)
- [Compatibility](wiki/information/compatibility.md)
- [Release notes](wiki/logs)
