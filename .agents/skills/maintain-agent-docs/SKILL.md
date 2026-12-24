---
name: maintain-agent-docs
description: How AGENTS.md and the .agents/ docs of this repository are organized, and the steps to keep them current. Use at the start and end of every task that changes the repository.
metadata:
  tags: agents/skill
  updated: "2026-12-24"
---

# Maintain Agent Docs

`AGENTS.md` and `.agents/**` are written for AI agents and cover only this repository. Human docs are `README.md` and `wiki/`; do not copy them here. Describe dependent plugins and MCAgents only at the contract level.

## Folder Map

| Folder | Holds |
|--------|-------|
| `architecture/` | Modules, shared code rules, agent contract, scheduling |
| `build/`, `ci/` | Gradle build and workflows |
| `skills/{skill-name}/SKILL.md` | Procedures for changing this repository, one folder each |
| `state/` | Status, open work, known issues |
| `history/` | `history-index.md` and `{YYYY}/{MM}/{YYYY-MM-DD}-{slug}.md`, append-only |
| `decisions/` | `decisions-index.md` and `{NNNN}-{slug}.md` |

## Skills

- `.agents/skills/` is for people who change this repository. Root `skills/` is for developers of other plugins and is published: public contract only.
- Every skill does one job and stands alone: all facts are inside its `SKILL.md`. A link may only be extra.
- When a provider function or public signature changes, the `skills/` file that shows it changes in the same commit.

## Conventions

- File names are lowercase kebab-case and unique across `.agents/`, except `SKILL.md`.
- Inside `.agents/`, link by file name: `[[module-layout]]`. Link to skills, and from skills, by relative path. `AGENTS.md` uses relative links only.
- Frontmatter starts on line 1 with `name` and `description`; every file has one `agents/*` type tag.

## Steps

1. Before a task, read `AGENTS.md`, the three state files and the docs that cover the paths you will touch.
2. Update the owning doc in the commit that makes it wrong, and `wiki/information/modules.md` when a public type changes.
3. At the end, write the history entry, add it to `history-index.md`, and update `project-status.md`, `open-work.md` and `known-issues.md`.
4. Both commands must print nothing:
   ```bash
   find .agents -name '*.md' -not -name SKILL.md -exec basename {} \; | sort | uniq -d
   for f in AGENTS.md $(find .agents -name '*.md'); do head -n1 "$f" | grep -qx -- '---' || echo "$f"; done
   ```
