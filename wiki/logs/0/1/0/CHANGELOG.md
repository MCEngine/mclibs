# Changelog: 0.1.0

**Released:** 2026-12-22

The first release. MCLibs holds the code that MCEngine family plugins used to copy into
each jar.

## Added

- `api`: the account key, and the contract between plugins and the AI provider.
- `common`: the shared `accounts` table for SQLite, MySQL and PostgreSQL, the central
  server client, and text helpers.
- `bukkit`: one scheduler for Spigot, Paper and Folia, AI tool registration, player head
  textures and chat messages.
- The `MCLibs-0.1.0.jar` server plugin. It has no commands, no configuration and no
  storage.

## Upgrading

Install the jar when a plugin's release notes ask for MCLibs. Nothing uses it before that.
