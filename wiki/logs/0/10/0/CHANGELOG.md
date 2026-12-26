# Changelog: 0.10.0

**Released:** 2026-12-26

Changes the settings of every plugin with a command, and gives plugins a database for everything they kept in files.

## Added

- `/mclibs settings get`, `set`, `secret`, `reset` and `remove` for the settings of every plugin, in the game and in the console, with tab completion. It needs `mcengine.mclibs.command.settings`, which operators have. Read [Settings of every plugin](../../../../guides/settings.md).
- `/mclibs settings secret <plugin> <setting>` asks for a password, token or key. You type it as your next message, and it is stored encrypted.
- `plugins/MCLibs/local.db` holds what belongs to one server, such as items that wait until the shared database is back.
- For developers: `PluginSettings.change` changes a setting at once and saves it in the background, `PluginSettings.remove` removes an entry, `LocalData` keeps data on one server, and `DiskAccess` opens the folder of a plugin, for plugins that need files. `FollowUps` adds messages to an AI request that is still running.

## Changed

- The AI tool that shows settings only names long blocks, such as many professions, until someone asks for them. This saves tokens.
- The jar contains the license.

## Removed

- A `config.yml` in the folder of a plugin is ignored. Use the command.
