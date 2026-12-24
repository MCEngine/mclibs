---
name: Shared Code Rules
description: What belongs in MCLibs and how its public API may change.
tags:
  - agents/domain
updated: 2026-12-24
---

# Shared Code Rules

One MCLibs jar serves every dependent plugin on a server at once, so a change here reaches plugins that were built months earlier.

## What belongs here

- Code that at least two released plugins need and that means the same thing in each, or a client for a public service (GitHub, GitLab, Discord) that would otherwise be its own library. See [[0003-service-clients-in-mclibs]].
- Every library that a plugin of the family needs at run time, as a `libraries` entry of `plugin.yml`. See [[0005-runtime-libraries-in-mclibs]].
- Not here: anything one plugin owns, such as its tables, central server routes, permission nodes, or item formats.
- No command except `/mclibs version check`, no `config.yml`, no database, no `enable` switch: a switch would turn off every dependent plugin.

## How it may change

- A new service of `common` gets one function with its Javadoc in `MCLibsProvider`, or in `MCLibsGitProvider` when it is about GitHub, GitLab or versions, see [[0004-one-api-file]].
- Never remove or change a public type or method, or add an abstract method to an interface other plugins implement (`AgentTool`, `AgentService`, `PromptLibrary`), outside a major version. Add a default method or an overload. While the major version is `0`, a minor version counts as major.
- Never remove a `libraries` entry or lower its version while a released plugin uses it.
- A record component cannot be added without breaking its constructor. Use a new record, or a `with` method backed by an overloaded constructor.
- Classes that are not part of the contract stay package-private, as `BukkitPlatformScheduler` and `FoliaPlatformScheduler` are.
- Records that hold an API key leave it out of `toString()`, as `AgentsSettings` and `AgentRequest` do.
