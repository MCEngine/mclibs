---
name: Agent Entry File
description: Entry point for AI agents working in the mclibs repository, with its map, boundaries and links to the detailed agent docs.
tags:
  - agents/entry
updated: 2026-12-24
---

# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md` and `wiki/`.

`mclibs` builds MCLibs, a server plugin that holds the code MCEngine family plugins share. It runs on SpigotMC, PaperMC and Folia from one jar, and it is published as libraries that other plugins compile against. Its commands are `/mclibs version check`, `/mclibs settings`, `/mclibs token`, `/mclibs files` and `/mclibs log`. It keeps the settings and the logs of every plugin in one database, and its `config.yml` is the only one of the family.

## Tech Stack

- Java 25 toolchain, Gradle 9.9.4 wrapper, `io.github.mcengine.build-logic` 0.6.0 from the Gradle Plugin Portal (`build.gradle`).
- Spigot API for `bukkit`, Folia API for its `FoliaPlatformScheduler`, Gson from the server.
- JUnit 6 in every library module; Mockito in `bukkit`.

## Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Pure Java contracts: account key, AI provider contract, Git host contract, disk contract, access rules, log entries. Published. |
| `common/` | `MCLibsProvider`, the API file, `MCLibsGitProvider`, the API file for GitHub, GitLab and version checks, and pure Java helpers: shared `accounts` table, clients for the central server, GitHub, GitLab and Discord, HTTP, JSON, versions, text. Published. |
| `bukkit/` | Scheduler, server type, version check, AI service lookup, heads, messages, central server settings, the settings of every plugin, `ask` and `chat`, `MCLibsPlugin` and `plugin.yml`. Published, and builds the server jar. |
| `skills/` | Published skills for developers of other plugins: public contract only. |
| `.github/workflows/` | `publish.yml` and `release.yml`. |
| `wiki/`, `README.md` | Human documentation and release notes (`wiki/logs/`). |

## Key Boundaries

- Settings live in the database, credentials encrypted, and an AI never sees one. See [Decision 0008](.agents/decisions/0008-settings-in-the-database.md).
- Only MCLibs has files in its folder: settings, texts, local data and platform tokens of every plugin go through it. See [Decision 0011](.agents/decisions/0011-no-files-in-the-plugins.md) and [Decision 0012](.agents/decisions/0012-platform-tokens.md).
- The event and audit log of every plugin is recorded and stored here, and never holds chat, secrets or addresses. See [Decision 0013](.agents/decisions/0013-event-and-audit-log.md).
- Every public type is a contract with many plugins. See [Shared Code Rules](.agents/architecture/shared-code-rules.md).
- `common/src/main/java/io/github/mcengine/mclibs/common/MCLibsProvider.java` is the API file, with `MCLibsGitProvider.java` beside it: one delegating call per function. See [Module Layout](.agents/architecture/module-layout.md).
- `api` and `common` never import a server type; Folia types appear only in `FoliaPlatformScheduler`. See [Module Layout](.agents/architecture/module-layout.md).
- Never change `project-version` outside a release. See [Release Workflows](.agents/ci/release-workflows.md).

## External Integrations

- MCAgents implements `AgentService` and registers it with Bukkit's services manager; this repository holds only the contract and the lookup. See [Agent Contract](.agents/architecture/agent-contract.md).
- `common` calls the MCEngine central server through `CentralHttpClient`; the callers own the routes. It also holds the GitHub, GitLab and Discord clients. See [Module Layout](.agents/architecture/module-layout.md).
- `MCEngine/actions` workflows and the `io.github.mcengine.build-logic` plugin. See [Release Workflows](.agents/ci/release-workflows.md) and [Gradle Build](.agents/build/gradle-build.md).

## Documentation

- [Module Layout](.agents/architecture/module-layout.md): modules, packages and their dependencies
- [Shared Code Rules](.agents/architecture/shared-code-rules.md): what belongs here and how it may change
- [Agent Contract](.agents/architecture/agent-contract.md): how plugins and the AI provider meet
- [Platform Scheduling](.agents/architecture/platform-scheduling.md): the scheduler and its Folia switch
- [Gradle Build](.agents/build/gradle-build.md): build files, versions and commands
- [Release Workflows](.agents/ci/release-workflows.md): Publish and Release

## Skills

For changing this repository:

- [Add a Provider Function](.agents/skills/add-provider-function/SKILL.md): a new function of `MCLibsProvider`
- [Test in a Dependent Plugin](.agents/skills/test-in-dependent-plugin/SKILL.md): try an unreleased change
- [Build and Test](.agents/skills/build-and-test/SKILL.md): before every commit that changes code
- [Add Shared Code](.agents/skills/add-shared-code/SKILL.md): move duplicated plugin code here
- [Release a Version](.agents/skills/release-a-version/SKILL.md): ship an approved version
- [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md): keep these docs current

For developers of other plugins (published, public contract only):

- [Add Ask and Chat to a Command](skills/mclibs-add-ask-and-chat/SKILL.md)
- [Keep Settings in the Database](skills/mclibs-keep-settings/SKILL.md)
- [Ask a Person for a Secret](skills/mclibs-ask-for-secret/SKILL.md)
- [Give an Account an Inventory](skills/mclibs-use-account-inventories/SKILL.md)
- [Ask the AI Agent Service](skills/mclibs-ask-agent-service/SKILL.md)
- [Call the MCEngine Central Server](skills/mclibs-call-central-server/SKILL.md)
- [Call GitHub](skills/mclibs-call-github/SKILL.md)
- [Call GitLab](skills/mclibs-call-gitlab/SKILL.md)
- [Describe and Read Access to a Place](skills/mclibs-check-access/SKILL.md)
- [Check for a Newer Version](skills/mclibs-check-version/SKILL.md)
- [Compare Version Names](skills/mclibs-compare-versions/SKILL.md)
- [Hash Bytes or a File With SHA-256](skills/mclibs-hash-file/SKILL.md)
- [Read the Agent Settings of a Plugin](skills/mclibs-read-agent-settings/SKILL.md)
- [Read and Write JSON](skills/mclibs-read-json/SKILL.md)
- [Read a REST API](skills/mclibs-read-rest-api/SKILL.md)
- [Read a Saved Prompt](skills/mclibs-read-saved-prompt/SKILL.md)
- [Read a Log](skills/mclibs-read-log/SKILL.md)
- [Record a Log](skills/mclibs-record-log/SKILL.md)
- [Read the Server Type](skills/mclibs-read-server-type/SKILL.md)
- [Register a Tool for the AI](skills/mclibs-register-ai-tool/SKILL.md)
- [Schedule a Task on Any Server](skills/mclibs-schedule-task/SKILL.md)
- [Send a Discord Message](skills/mclibs-send-discord-message/SKILL.md)
- [Send a Chat Message](skills/mclibs-send-message/SKILL.md)
- [Show a Head With a Texture](skills/mclibs-show-player-head/SKILL.md)
- [Store Items in a Database](skills/mclibs-store-items/SKILL.md)
- [Use Text Files](skills/mclibs-use-files/SKILL.md)
- [Use the Token of a Platform](skills/mclibs-use-platform-token/SKILL.md)
- [Unload Empty Worlds](skills/mclibs-unload-worlds/SKILL.md)
- [Use a Database Driver Without Listing It](skills/mclibs-use-runtime-libraries/SKILL.md)
- [Store Data for an Account](skills/mclibs-store-account/SKILL.md)

## State and History

- [Project Status](.agents/state/project-status.md): current state of the repository
- [Open Work](.agents/state/open-work.md): in-progress and planned work
- [Known Issues](.agents/state/known-issues.md): known bugs and limitations
- [History Index](.agents/history/history-index.md): chronological record of changes
- [Decisions Index](.agents/decisions/decisions-index.md): significant technical decisions

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md).
