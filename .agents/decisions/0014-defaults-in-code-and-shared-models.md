---
name: 0014 Defaults in Code and Shared Models
description: Plugins declare setting defaults in Java, and one AI key and model per modality is shared by all.
tags:
  - agents/decision
date: 2027-01-01
status: accepted
related:
  - "[[0008-settings-in-the-database]]"
---

# 0014 Defaults in Code and Shared Models

## Context

Each plugin shipped a `settings.yml` in its jar, most with an `agents` block of its own. The owner read the file as settings that are not in the database, and did not want to set models plugin by plugin.

## Decision

- `PluginSettings.load(plugin, defaults)` takes the defaults as YAML text held in the code of the plugin. No plugin has a `settings.yml`.
- `agents.token` and `agents.{modality}` are settings of MCLibs. `AgentsConfig` reads them for every plugin.

## Consequences

- Breaking: `load(plugin)` and `AgentsConfig.read(config)` are gone, so a plugin built for 0.14.0 does not run on 0.15.0.
- A model can no longer differ between plugins.
