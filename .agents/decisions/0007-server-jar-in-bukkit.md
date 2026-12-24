---
name: 0007 Server Jar in bukkit
description: The platforms/engine module is gone; bukkit holds the plugin class, the Folia scheduler and plugin.yml, and builds the server jar.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[module-layout]]"
  - "[[platform-scheduling]]"
---

# 0007 Server Jar in bukkit

## Context

`platforms/engine` held two classes and `plugin.yml`. The owner wants no plugin of the family to keep that module. The Folia scheduler needs the Folia API, while the rest of `bukkit` must run on Spigot.

## Decision

- `bukkit` holds everything of `platforms/engine` and builds the server jar.
- `bukkit` compiles against the Folia API. The `compileSpigot` task, part of `check`, compiles every class but `FoliaPlatformScheduler` against the Spigot API, so a call that only Paper or Folia has still fails the build.
- `PlatformSchedulers` chooses the scheduler itself, so `FoliaPlatformScheduler` stays package-private.

## Consequences

- The published `bukkit` library contains `MCLibsPlugin` and `FoliaPlatformScheduler`, but no `plugin.yml`.
- `compileSpigot` compiles `bukkit` a second time.
