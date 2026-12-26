---
name: 0011 No Files in the Plugins
description: Plugins write no files; settings, content and data of one server are in databases that MCLibs opens.
tags:
  - agents/decision
date: 2026-12-26
status: accepted
related:
  - "[[0008-settings-in-the-database]]"
---

# 0011 No Files in the Plugins

## Context

The owner wants no plugin to read or write a file on the disk: only its memory and the database. MCAgentsChat is the one plugin that may.

## Decision

- What a server owner writes, such as professions, mob rewards or prompts, is a setting of its plugin. No new table is needed, and every server of a network has the same.
- `PluginSettings.change` lets menus and commands change settings at once. `/mclibs settings` changes them by hand, in place of a `config.yml` that a plugin moved into the database.
- `LocalData` holds what must work while the shared database is away, such as items that are not saved yet, or what belongs to one server, such as its name. It is always SQLite.
- `DiskAccess` is the contract for files. MCAgents implements it. Any plugin may use it, also of other developers, but each reaches only its own folder.
- `LocalData.files` keeps the text files of a plugin in `local.db`, through the same contract `DiskFolder`. No folder of a plugin other than MCLibs holds a file, except the `.db` of a plugin on SQLite. Files that must be real, such as staged jars and the scripts of MCAgentsChat, are below `plugins/MCLibs/`.
- `/mclibs files` lets a person read and delete these texts.
- `AgentCommands.enable` gives the AI two file tools for the text files of the plugin a conversation is about, with the node `{permission}.files`. Whoever lacks the node is never offered them, which costs no tokens. They reach text files only: never a key, a database or anything that can run, so no prompt can put a program on the server.
- Files that stay are those that are the feature or cannot be elsewhere: SQLite databases, the `config.yml` of MCLibs (it says where the database is), `settings.key` (it must not be beside what it protects), and jars and world folders that the server itself reads.

## Consequences

- A `config.yml` of an older version is ignored, also by `getConfig()`, and `PluginSettings.load` warns about it.
- A credential cannot be given with `set`, because the server logs commands. `secret` asks for it.
