---
name: Git Provider and Version Check
description: One entry for GitHub and GitLab, their contract in api, and the version check every plugin uses.
tags:
  - agents/history
date: 2026-12-24
related:
  - "[[0006-git-provider-and-version-check]]"
---

# Git Provider and Version Check

## Changes

- Added `MCLibsGitProvider`, `api.git`, `common.git.github` and `common.git.gitlab`, see [[0006-git-provider-and-version-check]].
- Added `bukkit.version` with `PluginVersions`, and `/mclibs version check`.
- Added `AgentAccess` and `AgentsConfig.access`, the model and key a plugin's provider hands out.
- `MCLibsPlugin` picks the Folia scheduler in `onEnable`. Dependent plugins still enable later.
- Added the published skill `mclibs-check-version`.
- Released in 0.5.0.

## Verification

- `./gradlew build` passed.
- `MCLibsGitProvider.checkVersion` read the newest tag of a repository on github.com and of one on gitlab.com.
- Not run on a server.
