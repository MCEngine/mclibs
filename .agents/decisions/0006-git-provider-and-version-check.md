---
name: 0006 Git Provider and Version Check
description: GitHub, GitLab and version checks have their own API file, a contract in api, and one call for every plugin.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[0003-service-clients-in-mclibs]]"
  - "[[0004-one-api-file]]"
---

# 0006 Git Provider and Version Check

## Context

The owner wants every plugin to say when a newer version exists, from the tags of its own repository on GitHub or GitLab, with the version written only in the Gradle build. The Git clients existed, but their contract lay in `common` beside the implementations.

## Decision

- `common.MCLibsGitProvider` is the entry to GitHub, GitLab and version checks. It follows the rules of [[0004-one-api-file]].
- `GitHost` and its records are in `api.git`, free of HTTP types. The hosts are in `common.git.github` and `common.git.gitlab`.
- `PluginVersions.enable` in `bukkit.version` is all a plugin calls. It wraps the plugin's command, so no plugin has its own code for `version check`.
- The version and the repository come from `plugin.yml` (`version` and `website`). A token is only needed for a private repository.
- The hosts answer a missing and a hidden repository the same way, so an empty result mentions the token.

## Consequences

- The Git types moved, which breaks code that used them. Only MCPackage did, up to 0.15.0. `latestTag` and `hasNewerTag` gave way to `latestVersion`.
- MCLibs has a command, `/mclibs version check`, but still no configuration.
