---
name: 0002 Typed Agent Service
description: Plugins reach the AI provider through an interface in MCLibs and the Bukkit services manager, not by reflection.
tags:
  - agents/decision
date: 2026-12-22
status: accepted
related:
  - "[[agent-contract]]"
---

# 0002 Typed Agent Service

## Context

Plugins must work without MCAgents and must not compile against it, so each one bound it by reflection. That took an adapter, a registrar, a bridge and a settings reader per plugin, and a renamed method failed only at run time.

## Decision

Put the contract, `AgentService` and `AgentTool`, in MCLibs `api`. The provider implements and registers it with Bukkit's services manager. Plugins look it up with `AgentServices`.

## Alternatives

- Move the reflective bridge into MCLibs unchanged: one copy instead of many, but still unchecked by the compiler.

## Consequences

All reflection between plugins and the provider goes away. The provider must depend on MCLibs. Older providers that do not register the service are treated as absent. See [[agent-contract]].
