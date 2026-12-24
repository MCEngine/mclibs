---
name: Platform Scheduling
description: The PlatformScheduler contract, its two implementations and how Folia is selected.
tags:
  - agents/domain
source-paths:
  - bukkit/src/main/java/io/github/mcengine/mclibs/bukkit/scheduler/
  - platforms/engine/src/main/java/io/github/mcengine/mclibs/engine/
updated: 2026-12-22
---

# Platform Scheduling

`PlatformScheduler` is the only scheduler dependent plugins use. `PlatformSchedulers.create(plugin)` returns the one for the running server.

| Class | Where | Used on |
|-------|-------|---------|
| `BukkitPlatformScheduler` | `bukkit`, package-private | Spigot, Paper (the default) |
| `FoliaPlatformScheduler` | `platforms/engine`, package-private | Folia |

`MCLibsPlugin.onEnable` calls `PlatformSchedulers.use(...)` when `io.papermc.paper.threadedregions.RegionizedServer` exists. Every dependent plugin lists MCLibs under `depend`, so it enables after the choice is made.

## Rules

- `run*` methods always queue. `execute*` methods run at once when `owns(...)` is true for the current thread.
- Both implementations drop the task of an entity that is gone and call `retired` when one is given. A player counts as gone when offline, not when dead.
- Delays and periods below one tick become one tick.
- `BukkitPlatformSchedulerTest` covers the Bukkit side. The Folia side has no automated test: it needs a running Folia server.
