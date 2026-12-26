---
name: 0009 Ask and Chat for Every Plugin
description: Each plugin gets ask and chat subcommands from MCLibs, which give the AI only the tools of that plugin.
tags:
  - agents/decision
date: 2026-12-26
status: accepted
related:
  - "[[0002-typed-agent-service]]"
  - "[[0008-settings-in-the-database]]"
---

# 0009 Ask and Chat for Every Plugin

## Context

Sending every tool of every plugin with each message wastes tokens. The owner wants `/{command} ask <text>` and `/{command} chat [text]` in every plugin, without copies of the chat code.

## Decision

- `AgentCommands.enable` wraps the command of a plugin and takes `ask` and `chat`, as `PluginVersions.enable` takes `version check`. It also registers the settings tools.
- `AgentServices.register` remembers the tool names of each plugin. They are what the AI gets for that plugin, less those the player has no permission for.
- `bukkit.agent.AgentChat` is the contract of the chat itself. MCAgentsChat implements it, because conversations, one message at a time and the display of answers are its job already. Without MCAgentsChat both subcommands only say that it is missing.

## Consequences

- A plugin adds one line of code and three permission nodes: `ask`, `chat`, `settings`.
- MCLibs still knows neither MCAgents nor MCAgentsChat, only contracts.
