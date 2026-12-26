---
name: Agent Contract
description: How plugins and the AI provider meet through AgentService and the Bukkit services manager.
tags:
  - agents/domain
source-paths:
  - api/src/main/java/io/github/mcengine/mclibs/api/agent/
  - bukkit/src/main/java/io/github/mcengine/mclibs/bukkit/agent/
updated: 2026-12-22
---

# Agent Contract

`AgentService` in `api.agent` is the whole contract between a plugin and the AI provider. Neither side names a type of the other.

## Flow

1. The provider plugin (MCAgents) lists `MCLibs` under `depend`, implements `AgentService` and registers it with Bukkit's services manager when it enables. The server unregisters it when the provider disables.
2. A plugin calls `AgentServices.find(plugin)` each time it needs the service, and `AgentServices.register(plugin, tools)` once from `onEnable`.
3. Without a provider, `find` is empty and `register` logs one line and returns `false`. Plugins keep working without AI.

## Rules

- `AgentService.send(AgentRequest)` is the only way to prompt. `tools == null` lets the provider choose the tools; a list restricts the agent to exactly those tools.
- A blank `AgentRequest.token` spends the caller's own key. `ToolCaller.SERVER` is the server.
- `AgentRequest.followUps` carries messages that a person adds while the AI works. The sender calls `offer`; the provider calls `open`, `take`, `closeIfEmpty` and `close`.
- `AgentCredential` reports only whether a key exists. No method hands out a player's key.
- `AgentTool.getPermission()` is abstract on purpose: each plugin names its own node.
- `AgentTool.needsConfirmation()` is `false` by default. The provider runs a tool that answers `true` only after the caller confirmed the call, because the AI reads text that players wrote.
- `AgentsSettings.GLOBAL` (`global`) defers a value to the provider; the resolve methods take the result of `find`.
