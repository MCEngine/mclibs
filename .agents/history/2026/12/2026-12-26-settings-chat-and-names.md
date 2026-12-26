---
name: Settings, Chat and Names
description: MCLibs keeps the settings of every plugin, adds ask and chat to their commands, and finds accounts by name.
tags:
  - agents/history
date: 2026-12-26
related:
  - "[[0008-settings-in-the-database]]"
  - "[[0009-ask-and-chat-for-every-plugin]]"
  - "[[0010-unique-account-names]]"
---

# Settings, Chat and Names

- Added `bukkit.settings` and `common.settings`: one store for the settings of every plugin on SQLite, MySQL, PostgreSQL, MongoDB or the central server, with encrypted credentials and AI tools.
- Added `AgentCommands` and `AgentChat`: `ask` and `chat` for the command of any plugin.
- Added `AccountInventories`, `AccountNames`, `NamedAccount`, `AccountPages`, the `account_names` table, `CentralAccountNames`, `AccountLookup` and the account tools.
- Added `FunctionTool` and `ItemSlots`, which several plugins had their own copy of.
- MCLibs has a `config.yml` now.

Checked: `./gradlew build` passes, and the settings store and the name table on real SQLite, MySQL, MariaDB, PostgreSQL and MongoDB servers. Not run on a live Minecraft server.
