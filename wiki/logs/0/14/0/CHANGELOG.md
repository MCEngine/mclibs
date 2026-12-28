# Changelog: 0.14.0

**Released:** 2026-12-28

MCLibs keeps an event log and an audit log for every plugin.

## Added

- `/{command} log events` and `/{command} log audit` show what happened in a plugin and who changed what, with filters for the player, the type, the severity, the time and the server. `/mclibs log` shows all plugins together. Each command needs its own permission, which operators have.
- Every use of a command, every menu, every use of an AI tool, each changed setting, failed and slow database calls, warnings, joins and leaves, and an hourly line on memory, threads and tick rate are recorded.
- Whoever may read a log can ask the AI about it.
- Entries wait on the disk of the server while the database is away. Events are kept 90 days and the audit log 365. The block `log` in `plugins/MCLibs/config.yml` changes both.
- For developers: `PluginLogs`, `PluginLog.observe` and `LogDraft`, with the skills "Record a Log" and "Read a Log".

The log never holds chat, prompts, passwords, tokens, keys, network addresses, coordinates or the contents of items.

## Upgrading

Stop the server, replace the jar and start it. With `database.type: central`, update the central server to 1.8.0 too. Plugins that do not use the log yet keep working.
