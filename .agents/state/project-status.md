---
name: Project Status
description: Current state of the mclibs repository, including capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2027-01-02
---

# Project Status

> [!abstract] Snapshot
> The three modules are implemented and build. `project-version` is `0.17.0`. Plugins declare setting defaults in code and share one AI key and model per modality, see [[0014-defaults-in-code-and-shared-models]].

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
- Settings of every plugin in one database, with encrypted credentials and AI tools: complete, see [[0008-settings-in-the-database]]
- `/mclibs settings`, settings that a plugin changes itself, and the local database: complete, see [[0011-no-files-in-the-plugins]]
- Text files of every plugin in the local database, with `/mclibs files`: complete, see [[0011-no-files-in-the-plugins]]
- Tokens of GitHub, GitLab and other platforms for every plugin, with `/mclibs token`: complete, see [[0012-platform-tokens]]
- Event log and audit log of every plugin, with `/mclibs log`: complete, see [[0013-event-and-audit-log]]
- `ask` and `chat` for the command of any plugin: complete, see [[0009-ask-and-chat-for-every-plugin]]
- Unique account names and the contract for account inventories: complete, see [[0010-unique-account-names]]
- Central server client, head textures, messages and text helpers: complete, see [[module-layout]]

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | passed | 2026-12-28 |
| On a server | none | not run | 2026-12-22 |

## Last Change

- [[2027-01-02-short-command|Short Command]]
- [[2026-12-28-event-and-audit-log|Event and Audit Log]]
