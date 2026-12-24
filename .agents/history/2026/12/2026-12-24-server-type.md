---
name: Server Type
description: ServerType tells Spigot, Paper and Folia apart for every plugin.
tags:
  - agents/history
date: 2026-12-24
---

# Server Type

- `bukkit.server.ServerType` with `current()` and `displayName()`. Only MCPackage needs it today. The owner asked for it here, so that one repository knows how servers differ.
- `PlatformSchedulers` asks `ServerType` instead of looking for the Folia class itself.
- New skill `mclibs-read-server-type`.
