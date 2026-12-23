---
name: 2026-12-23 Git and Discord
description: Moved the GitHub, GitLab and Discord libraries and code that several plugins duplicated into MCLibs.
tags:
  - agents/history
date: 2026-12-23
---

# 2026-12-23 Git and Discord

## Summary

MCLibs now holds the GitHub, GitLab and Discord clients that were libraries of their own, the HTTP, JSON and version code of MCPackage, and the central server signing and access rules MCRealm and MCMultiverse both carried.

## Plan

| Task | Branch | Scope |
|------|--------|-------|
| 1 | `feat/git-and-discord` | The code, tests, wiki and agent docs |
| 2 | `release/0.2.0` | The version and its changelog. Minor: only additions |

### Task 1: feat/git-and-discord

- Added: `common.http`, `common.json`, `common.version`, `common.git`, `common.discord`, `common.central.auth`, `common.central.config`, `api.access` and `bukkit.config`, with tests and a `package-info.java` each.
- Fixed while moving Discord: the rate limiter overflowed and waited forever, and messages dropped from a full queue or left at shutdown never reported a result.
- Fixed while moving Git: a token is no longer sent to other hosts that an answer links or redirects to.
- Fixed: `.gitignore` hid `.agents/build/`, so [[gradle-build]] was missing from the repository.
- Decided: [[0003-service-clients-in-mclibs]].

### Task 2: release/0.2.0

- Set `project-version` to `0.2.0` and added `wiki/logs/0/2/0/CHANGELOG.md`. Task 1 merged as pull request 3.

## Verification

- `./gradlew build` passed with 108 tests.
- Not run on a server, nor against the real services.
