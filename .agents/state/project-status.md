---
name: Project Status
description: Current state of the mclibs repository, including capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2026-12-25
---

# Project Status

> [!abstract] Snapshot
> The three modules are implemented and build. `project-version` is `0.7.0`.

## Implemented Capabilities

- Skills for developers of other plugins, under `skills/`: complete
- One API file for the services of `common`, `MCLibsProvider`: complete, see [[0004-one-api-file]]
- Runtime libraries of the whole family in one `plugin.yml`: complete, see [[0005-runtime-libraries-in-mclibs]]
- Account key and the shared `accounts` table for SQLite, MySQL and PostgreSQL: complete, see [[module-layout]]
- AI provider contract, lookup and tool registration: complete, see [[agent-contract]]
- Scheduler for Spigot, Paper and Folia: complete, see [[platform-scheduling]]
- Server software, Spigot, Paper or Folia, in `ServerType`: complete, see [[platform-scheduling]]
- GitHub, GitLab and Discord clients on one HTTP layer: complete, see [[module-layout]]
- Version check for every plugin, from its tags: complete, see [[0006-git-provider-and-version-check]]
- Central server signing, endpoint settings and access rules: complete, see [[module-layout]]
- Item codec for databases, `StoredItems`, and database addresses, `JdbcUrls`: complete, see [[module-layout]]
- Central server client, head textures, messages and text helpers: complete, see [[module-layout]]

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | passed, 128 tests | 2026-12-25 |
| On a server | none | not run | 2026-12-22 |

## Last Change

- [[2026-12-25-mclibs-name-and-worlds|MCLibs Name and Worlds]]
