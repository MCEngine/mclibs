---
name: Code Defaults and Shared Models
description: Setting defaults moved into code and the AI key and models became settings of MCLibs, version 0.15.0.
tags:
  - agents/history
date: 2027-01-01
---

# Code Defaults and Shared Models

- `PluginSettings.load` takes the defaults as text; `settings.yml` is no longer read.
- MCLibs keeps `agents.token` and the nine `agents.{modality}` settings for every plugin; `AgentsConfig.shared()` reads them.
- A `provider:model` name keeps its case.
- Decision [[0014-defaults-in-code-and-shared-models]].
