---
name: 2026-12-22 Shared Library
description: Created MCLibs with the code that MCEngine family plugins had copied into each repository.
tags:
  - agents/history
date: 2026-12-22
---

# 2026-12-22 Shared Library

## Summary

The repository held only a README. It now builds MCLibs, the server plugin that carries the shared code, and its published libraries.

## Plan

| Task | Branch | Scope |
|------|--------|-------|
| 1 | `feat/shared-library` | The modules, tests, workflows, wiki and agent docs |
| 2 | `release/0.1.0` | The first version and its changelog |

### Task 1: feat/shared-library

- Added: `api`, `common`, `bukkit` and `platforms/engine` with 22 tests, the Gradle build, `publish.yml` and `release.yml`.
- Added: `README.md`, `wiki/guides/`, `wiki/information/`, `AGENTS.md` and `.agents/`.
- Decided: [[0001-shared-code-as-a-server-plugin]] and [[0002-typed-agent-service]].

### Task 2: release/0.1.0

- Set `project-version` to `0.1.0` and added `wiki/logs/0/1/0/CHANGELOG.md`.

## Verification

- `./gradlew build` passed. The jar holds the classes of all four modules, the three `accounts` schemas and an expanded `plugin.yml`.
- Not run on a server.
