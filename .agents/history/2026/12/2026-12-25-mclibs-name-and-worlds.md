---
name: MCLibs Name and Worlds
description: The repository and its artifacts are named mclibs, and MCLibs helps plugins to unload empty worlds.
tags:
  - agents/history
date: 2026-12-25
---

# MCLibs Name and Worlds

- The owner renames the repository from `plugin-libs` to `mclibs`. The artifacts are `mclibs-api`, `mclibs-common` and `mclibs-bukkit` from 0.8.0 on. The old artifacts end at 0.7.0.
- `build.gradle` takes the repository to publish to from `GITHUB_REPOSITORY`, so a release works before and after the rename.
- New: `IdleWorlds` and `LastPlace` in `bukkit.world`, for MCMultiverse and MCRealm, and the skill `mclibs-unload-worlds`.

Checked: `./gradlew build` passes. Not run on a live server.
