# Changelog: 0.9.0

**Released:** 2026-12-26

Keeps the settings of every plugin in one database, adds an AI chat to the command of every plugin, and lets clans, parties and other groups own an inventory.

## Added

- The settings of every plugin are in one database: SQLite without any setup, or MySQL, MariaDB, PostgreSQL, MongoDB or the central server for a whole network. The plugins have no `config.yml` anymore. Read [Settings of every plugin](../../../../guides/settings.md).
- An AI agent can read and change settings for you, and asks before it saves. It never sees a password, token or key: you type it in the chat, it is stored encrypted with AES-256-GCM, and the AI only hears whether it worked.
- `settings.key` in the folder of MCLibs encrypts these values. MCLibs makes it when it is missing. Servers that share a database need the same file.
- `ask` and `chat` for the command of every plugin, such as `/mcrealm ask <text>`. The AI gets only the tools of that plugin the player may use. It needs MCAgentsChat.
- For developers: `AccountInventories` gives any kind of account an inventory and an ender chest, with a unique name to find it by.

## Changed

- MCLibs has a `config.yml` now, the only one of all plugins. It says where the database is.
- A plugin uses the shared database of MCLibs for its own data too, unless you chose another one for it.

## Upgrading

Replace the jar and restart. Plugins built for older versions keep working. For servers that share a database, start one first and copy its `settings.key` to the others. The central server must be 1.2.0 or newer.
