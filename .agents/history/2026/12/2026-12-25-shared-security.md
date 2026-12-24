---
name: Shared Security
description: Signed central requests, safe item reading, encrypted database addresses and limits on every HTTP answer.
tags:
  - agents/history
date: 2026-12-25
---

# Shared Security

From a security audit of the whole plugin family.

- `CentralHttpClient` sent every key as a bearer token, also over plain `http`. It now signs with an issued key and refuses an unsafe address.
- `BukkitPlatformScheduler` ran a task on the player object of an old connection after a rejoin, which could lose or double items.
- `HttpDeadline`: an answer that stalled in its body never ended. `JdkHttpTransport` and `CentralHttpClient` also limit the size.
- `GitHost.download` refuses plain `http`. A GitLab link to an outside address is no longer rewritten.
- New: `StoredItems` in `bukkit.item`, `JdbcUrls` in `common.sql`, `AgentTool.needsConfirmation()`, and a warning when Java has no post-quantum key exchange.
