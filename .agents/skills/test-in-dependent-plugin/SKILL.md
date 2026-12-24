---
name: test-in-dependent-plugin
description: Tries an unreleased MCLibs change inside a plugin that depends on it. Use when a change must be proven in that plugin before a release.
metadata:
  tags: agents/skill
  updated: "2026-12-24"
---

# Test in a Dependent Plugin

1. In this repository, publish the libraries to the local Maven cache:
   ```bash
   ./gradlew publishToMavenLocal
   ```
2. In the dependent plugin, add `mavenLocal()` to `repositories` and set the `io.github.mcengine:plugin-libs-*` version to `project-version` of this repository's `gradle.properties`.
3. Run `./gradlew build` there.
4. Undo both edits. Never commit `mavenLocal()`: the released plugin must build from GitHub Packages.
