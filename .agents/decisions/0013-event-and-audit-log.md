---
name: 0013 Event and Audit Log
description: MCLibs records, stores and shows the event log and the audit log of every plugin; each plugin only says what its changes mean.
tags:
  - agents/decision
date: 2026-12-28
status: accepted
related:
  - "[[0008-settings-in-the-database]]"
  - "[[0011-no-files-in-the-plugins]]"
---

# 0013 Event and Audit Log

## Context

The owner wants every plugin to have a log, as detailed as possible. Eighteen plugins with a queue, tables and commands of their own would be eighteen copies.

## Decision

- One table, `plugin_log`, in the database of MCLibs holds the entries of all plugins. SQLite gets its own file, `log.db`, so writing it never holds up the settings.
- `PluginLogs` is the entry point of a plugin: `of` gives its `PluginLog`, `enable` adds `/{command} log` and the AI tool, `entries` reads.
- `PluginLog.observe` puts a proxy before the storage interface of a plugin. The plugin supplies one `ChangeDescriber`; the proxy adds the result, the duration, failures and slow calls. So a change is recorded wherever it comes from: command, menu, AI or another plugin.
- `LogContext` carries who acts and one id per action over threads. Commands, AI tools, `PlayerContexts` (events) and `ContextScheduler` set or pass it. An own executor needs `LogContext.keep`.
- Entries wait in `LogQueue`, are stored in batches by `LogWriter`, and go to `LogSpool` in `local.db` while the database is away.
- The central server stores them under `/api/mclibs/log`, from server-axum 1.8.0 on.

## Never Recorded

Chat, prompts, passwords, tokens, keys, addresses, coordinates and item contents. A command word appears only when the tab completion offers it, otherwise as `?`. Credentials in settings appear as `(hidden)`, and `LoggerEntries` cuts addresses out of console warnings.

## Consequences

- MCRealm and MCMultiverse keep the logs they have.
- A `LogRefusedException` means that a batch can never be stored: it is put aside in `local.db` and does not block the next one.
- Pages are bounded at the cursor on both `at` and the id, or PostgreSQL reads every page before it.
