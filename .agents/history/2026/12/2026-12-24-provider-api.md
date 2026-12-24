---
name: 2026-12-24 Provider API
description: Added MCLibsProvider, the one entry point to the services of common.
tags:
  - agents/history
date: 2026-12-24
---

# 2026-12-24 Provider API

## Summary

`MCLibsProvider` in `common` is the one API file of MCLibs. Nothing was removed or changed.

## Plan

| Task | Branch | Scope |
|------|--------|-------|
| 1 | `refactor/provider-api` | The provider, its source test, agent docs, wiki |
| 2 | `docs/agent-skill` | Skills for users and for this repository |
| 3 | `release/0.3.0` | The version and its changelog |

## Verification

- `./gradlew build` passed with 109 tests.
- Not run on a server.
