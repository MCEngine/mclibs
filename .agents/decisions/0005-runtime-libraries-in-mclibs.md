---
name: 0005 Runtime Libraries in MCLibs
description: The plugin.yml of MCLibs lists every runtime library of the family, so no other plugin lists any.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[shared-code-rules]]"
  - "[[gradle-build]]"
---

# 0005 Runtime Libraries in MCLibs

## Context

Each plugin listed its own database drivers and connection pool under `libraries`. The same library was downloaded and loaded once per plugin, and versions drifted, some with known vulnerabilities.

## Decision

- `platforms/engine/src/main/resources/plugin.yml` lists every library that a plugin of the family needs at run time, always at its newest release.
- A plugin that lists `MCLibs` under `depend` finds these classes, because the server lets a plugin see the libraries of the plugins it depends on, also through another plugin. It has no `libraries` block of its own.

## Consequences

- One update of MCLibs updates a library on the whole server.
- A new version can reach a plugin that was built against an older one, so read the release notes of a library before raising its major version.
- Every server downloads all libraries once, also those of databases it does not use.
- Classes the server itself ships win over these entries: Spigot and Paper bring their own SQLite and MySQL drivers.
- A new library is added here first and released, then used in the plugin.
