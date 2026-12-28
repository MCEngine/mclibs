---
name: Command Visibility
description: Players are told only about the commands they may use.
tags:
  - agents/history
date: 2026-12-28
---

# Command Visibility

The owner reported that the plugins told players about operator commands. Bukkit prints the `usage` of `plugin.yml` to
everyone, whatever they may do, and sends a command without a `permission` to every client.

- `/mclibs` and its groups `settings`, `token` and `files` list only the commands the reader may use, and `/mclibs` is hidden from a player who may use none.
- The usage line of `/mclibs`, which the server prints to everyone, names no subcommand.
- `help` of a plugin that has no help of its own shows `version check` only to someone who may use it.

## Tests

- `PluginDescriptorTest` fails when a command has no declared node or its `usage` names subcommands.

## Verification

- `./gradlew build` passed on 2026-12-28. Not run on a live server.
