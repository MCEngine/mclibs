---
name: Event and Audit Log
description: MCLibs keeps an event log and an audit log for every plugin.
tags:
  - agents/history
date: 2026-12-28
---

# Event and Audit Log

The owner asked for a log in every plugin besides MCRealm and MCMultiverse, as detailed as theirs. See [[0013-event-and-audit-log]].

- New packages `api.log`, `common.log` and `bukkit.log`, `/mclibs log` with the node `mcengine.mclibs.command.log`, and the block `log` in `config.yml`.
- `PlatformSchedulers.create` returns a scheduler that keeps who acts, and `AgentServices.register` records the use of each tool.
- Two published skills, `mclibs-record-log` and `mclibs-read-log`.
- Released as 0.14.0.

## Verification

- `./gradlew build` passed on 2026-12-28. The store tests ran on SQLite, PostgreSQL, MySQL, MariaDB, MongoDB and a running server-axum 1.8.0. Not run on a live Minecraft server.
