---
name: File Tools
description: AI tools for the text files of every plugin, for operators and players with the node.
tags:
  - agents/history
date: 2026-12-26
related:
  - "[[0011-no-files-in-the-plugins]]"
---

# File Tools

- `PluginFolder` in `common.disk` opens one folder safely, also against links. MCAgents uses it for `DiskAccess`.
- `AgentCommands.enable` registers `{plugin}_read_file` and `{plugin}_change_file` for every plugin with ask and chat, node `{permission}.files`. A change is confirmed. Keys, databases and programs are out of reach.
- `DiskFolder` gained `folders`.
