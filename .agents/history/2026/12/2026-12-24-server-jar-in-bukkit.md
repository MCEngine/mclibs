---
name: Server Jar in bukkit
description: platforms/engine deleted, its two classes and plugin.yml moved into bukkit.
tags:
  - agents/history
date: 2026-12-24
---

# Server Jar in bukkit

- `platforms/engine` is deleted: `MCLibsPlugin` is in `bukkit`, `FoliaPlatformScheduler` in `bukkit.scheduler`, `plugin.yml` in `bukkit/src/main/resources`. See [[0007-server-jar-in-bukkit]].
- `io.github.mcengine.build-logic` 0.5.0 builds the server jar into the root `build/libs/`.
- `PlatformSchedulers` chooses the scheduler of Folia itself. No public signature changed.
- Checked: `./gradlew build` passes, and a Paper call added to `MCLibsPlugin` fails `compileSpigot`. Not run on a server.
