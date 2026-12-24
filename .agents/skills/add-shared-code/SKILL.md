---
name: add-shared-code
description: Moves code that several plugins duplicate into MCLibs. Use when the same class or logic exists in two or more dependent plugins.
metadata:
  tags: agents/skill
  updated: "2026-12-24"
---

# Add Shared Code

1. Check that it belongs here: at least two released plugins need it and it means the same in each, or it is a client for a public service. Never a plugin's own tables, central server routes, permission nodes or item formats. MCLibs has no command besides its version check, and no `config.yml`, database or `enable` switch.
2. Compare every copy. Where they behave differently, find out which callers need which behaviour, and offer both or fix the wrong one. Never pick one silently.
3. Choose the lowest module that can hold it. Dependencies go one way: `api` <- `common` <- `bukkit` <- `platforms/engine`.

   | Module | Holds | May use |
   |---|---|---|
   | `api` | Interfaces, records, enums | The JDK only |
   | `common` | Pure Java helpers and clients | `api`, Gson, BouncyCastle (`common.central.auth` only) |
   | `bukkit` | Helpers on the Spigot API | `common`, Spigot. No Paper or Folia call |
   | `platforms/engine` | The plugin class and Folia code | All, Folia API |

4. Write it under `{module}/src/main/java/io/github/mcengine/mclibs/{module}/{package}/`, one responsibility per class, everything but the entry points package-private. A new package gets a `package-info.java`.
5. Keep it additive: no removed or changed public signature, no new abstract method on an interface that plugins implement (`AgentTool`, `AgentService`, `PromptLibrary`), no new record component. A record that holds a key leaves it out of `toString()`.
6. Add a test in the same module.
7. A service of `common` also gets one static function with Javadoc in `common/src/main/java/io/github/mcengine/mclibs/common/MCLibsProvider.java`: one delegating call, no logic.
8. In the same commit, show it in a `skills/mclibs-{verb}-{noun}/SKILL.md` (published, public contract only) and add the type to `wiki/information/modules.md`.
9. Run `./gradlew build`. No credential is needed.
