# MCLibs

MCLibs is the code that MCEngine family plugins share, as one server plugin for SpigotMC,
PaperMC and Folia. Install it once and every plugin that needs it uses the same copy.

It also keeps the settings of these plugins in one database, so a network sets them once and an AI agent can
change them for you: [Settings](wiki/guides/settings.md). `/mclibs settings` changes them without an AI,
`/mclibs log` shows what happened in each plugin and [who changed what](wiki/guides/logs.md),
`/mclibs token` keeps the tokens of GitHub, GitLab and other platforms for all plugins, `/mclibs files` shows the texts
they keep in the database, and `/mclibs version check` tells you whether a newer version exists. `/libs` is a short name of `/mclibs`. MCLibs also checks that once when the server starts. On its first start it lets the
server download the libraries these plugins need, such as database drivers, so the server needs
internet access once.

## Install

1. Download `MCLibs-{version}.jar` from the
   [releases](https://github.com/MCEngine/mclibs/releases).
2. Put it in the server's `plugins/` folder, beside the plugins that list `MCLibs` as a
   dependency.
3. Restart the server.

It needs Java 25. Use Java 25.0.5 or newer: from that version on, HTTPS connections use a post-quantum
key exchange (X25519MLKEM768). MCLibs logs a warning on an older one. Plugins that depend on MCLibs do not load without it.

## What is in it

| Module | Contents |
|---|---|
| `api` | The account key, the contract between plugins and the AI provider, the contract that GitHub and GitLab share, and access rules for worlds and realms. |
| `common` | `MCLibsProvider`, the one entry to these services: the shared `accounts` table, clients for the central server and Discord, and helpers for HTTP, JSON, versions and text. `MCLibsGitProvider` is the entry to GitHub, GitLab and the version check. |
| `bukkit` | One scheduler for Spigot, Paper and Folia, which of them the server is, AI tool registration, player heads, chat messages, the settings of every plugin, the `ask` and `chat` subcommands, the event log and audit log, and the version check every plugin uses. |

## Skills

The [skills](skills) folder has one `SKILL.md` for each job a plugin does with MCLibs, such as
calling GitHub or scheduling a task. Each file is enough on its own, for people and AI agents.

## Documentation

- [Use MCLibs in a plugin](wiki/guides/using-mclibs.md)
- [Settings of every plugin](wiki/guides/settings.md)
- [The log of every plugin](wiki/guides/logs.md)
- [Build MCLibs](wiki/guides/building.md)
- [What each module offers](wiki/information/modules.md)
- [Compatibility](wiki/information/compatibility.md)
- [Release notes](wiki/logs)

## License

MCLibs is open core. You may use, change and sell it under the
[MCEngine Open Core License](LICENSE), which is the MIT License with one added condition: if
you build on it, fork it, distribute it or sell it, say where the original comes from and
link to <https://github.com/MCEngine/mclibs>.
[Read what this means](https://mcengine.github.io/license/).
