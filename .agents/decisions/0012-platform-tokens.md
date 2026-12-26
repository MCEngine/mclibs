---
name: 0012 Platform Tokens
description: One encrypted table in MCLibs holds the tokens of GitHub, GitLab, Modrinth and other platforms for every plugin.
tags:
  - agents/decision
date: 2026-12-26
status: accepted
related:
  - "[[0006-git-provider-and-version-check]]"
  - "[[0008-settings-in-the-database]]"
---

# 0012 Platform Tokens

## Context

Eight plugins had a setting `version_check.token` and MCPackage one token per platform, so an owner typed the same token many times. The owner asked for one table: platform, type and token.

## Decision

- `PlatformTokens` in `bukkit.settings` is that table. The type is `global` or a project: `owner/repository`, or the project id of Modrinth.
- The token of a project wins over `global`. The version check also reads `GITHUB_TOKEN` and `GITLAB_TOKEN` after both.
- The rows are in the settings store under the owner `MCLibs.tokens`, with `platform/type` as the key. So they work with every database type and the central server, without a new table or route. The name holds no `/`, because the central route takes one path segment.
- A token is encrypted with `SettingsCipher`, bound to its row.
- `/mclibs token` sets them. The token is asked for with `SecretQuestion`, never typed in the command, and no command, event or AI tool returns it.
- Rows are kept in memory for 30 seconds, so a change on another server counts without a restart.

## Consequences

- `version_check.token` and the tokens of MCPackage are gone, without a migration.
- `PlatformTokens.find` may wait for the database, so callers use it off the game threads.
