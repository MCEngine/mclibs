---
name: Module Layout
description: The modules and packages of MCLibs and what each may depend on.
tags:
  - agents/domain
source-paths:
  - api/
  - common/
  - bukkit/
  - platforms/engine/
updated: 2026-12-22
---

# Module Layout

Four modules under the package root `io.github.mcengine.mclibs`. Dependencies point one way: `api` <- `common` <- `bukkit` <- `platforms/engine`.

| Module | Packages | May import |
|--------|----------|------------|
| `api` | `api.account`, `api.agent` | The JDK only |
| `common` | `common.sql`, `common.central`, `common.agent`, `common.text` | `api`, Gson |
| `bukkit` | `bukkit.scheduler`, `bukkit.agent`, `bukkit.item`, `bukkit.message` | `common`, `api`, Spigot API |
| `platforms/engine` | `engine` | Everything above, Folia API |

## Rules

- `api` holds interfaces, records and enums. Logic in it is limited to validating and normalizing its own values.
- `bukkit` compiles against Spigot, not Paper, so a Paper or Folia call does not compile there. Put it in `platforms/engine`.
- `common/src/main/resources/schema/accounts/` holds the only copy of the shared `accounts` table. It must stay byte for byte what installed databases already have.
