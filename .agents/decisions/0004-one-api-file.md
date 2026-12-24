---
name: 0004 One API File
description: MCLibsProvider in common is the one entry point to the services of common, as static functions.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[module-layout]]"
  - "[[shared-code-rules]]"
---

# 0004 One API File

## Context

Every MCEngine plugin gets one API file, `MC{Name}Provider` in `common`, so that an agent finds the whole API in one place. MCLibs is a library without state.

## Decision

- `io.github.mcengine.mclibs.common.MCLibsProvider` is a final class with a private constructor. Each static function makes one delegating call and carries the Javadoc that describes it.
- Nothing is registered with Bukkit's services manager: there is no state to hand out.
- The change is additive. Every class it calls stays public, because released plugins use them directly.
- Records, enums, contracts and the `bukkit` helpers are not wrapped.

## Consequences

- A new service of `common` gets a function in `MCLibsProvider` in the same change.
- A function of the provider is part of the contract: it follows [[shared-code-rules]].
- `MCLibsProviderTest` fails when the file gains a loop, a stream, a lock, a thread or an instance field.
