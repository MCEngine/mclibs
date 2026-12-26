---
name: Follow-ups
description: A person can add messages to an AI request that still runs, and the disk contract is open to every plugin.
tags:
  - agents/history
date: 2026-12-26
related:
  - "[[agent-contract]]"
  - "[[0011-no-files-in-the-plugins]]"
---

# Follow-ups

- Added `FollowUps` and `AgentRequest.withFollowUps`.
- `DiskAccess` is open to every plugin, each in its own folder.
- The first Publish of 0.10.0 failed: `LocalDataTest` had no SQLite driver. `bukkit` now has it for its tests. Nothing was published or tagged, so the version stays.
