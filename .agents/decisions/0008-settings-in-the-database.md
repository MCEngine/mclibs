---
name: 0008 Settings in the Database
description: MCLibs keeps the settings of every plugin in one database, and is the only plugin with a config.yml.
tags:
  - agents/decision
date: 2026-12-26
status: accepted
related:
  - "[[0001-shared-code-as-a-server-plugin]]"
  - "[[0004-one-api-file]]"
---

# 0008 Settings in the Database

## Context

The owner wants AI agents to change settings for people, every server of a network to have the same settings, and no `config.yml` in the plugins. An AI must never receive a credential, and a stored credential must be safe from quantum computers.

## Decision

- `bukkit.settings.PluginSettings.load` replaces `saveDefaultConfig`. The defaults are `settings.yml` in the jar of the plugin, with a comment for each. The database holds only what differs. The result fills `getConfig()`, so a plugin reads its settings as before.
- MCLibs has the only `config.yml`: where the database is, and under `local:` what counts on one server. SQLite is the default.
- A plugin whose `database.type` nobody chose uses the shared database of MCLibs for its data too, when it can.
- A credential is recognised by the last part of its path (`SettingValues.isSecret`) and stored with AES-256-GCM, bound to plugin and path. A 256-bit symmetric key is what post-quantum guidance asks for, so no other cipher is needed. The key is `settings.key` in the folder of MCLibs, made when missing.
- The database keeps a proof made with the key. A server with another key or none refuses to open the settings, because two keys in one database would leave each server with values it cannot read.
- The AI gets three tools for each plugin, in `SettingsTools`: read, change, and ask for a secret. It sees only whether a credential is set. `SecretQuestion` takes the next chat or console line of the person, and tells the AI only success or failure.
- When the database cannot be reached, plugins do not start. Running on defaults could harm the data of a network.

## Consequences

- MCLibs has configuration and storage now, which the first decisions excluded.
- Changes count after a restart, or after the `reload` of a plugin that has one.
- A plugin moves an existing `config.yml` into the database at its next start and renames the file to `config.yml.moved`. Writing a new `config.yml` is also the way to change settings by hand.
