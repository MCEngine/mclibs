---
name: Gradle Build
description: How the MCLibs Gradle build is configured, where its versions are pinned, and how to run it.
tags:
  - agents/domain
  - area/build
related:
  - "[Build and Test](../skills/build-and-test/SKILL.md)"
  - "[[module-layout]]"
source-paths:
  - build.gradle
  - settings.gradle
  - gradle.properties
  - common/build.gradle
  - bukkit/build.gradle
updated: 2026-12-23
---

# Gradle Build

| Path | Role |
|------|------|
| `build.gradle` | Applies `io.github.mcengine.build-logic` 0.4.1 from the Gradle Plugin Portal and names the plugin, which turns on its conventions: Java 25, repositories, module dependencies, JUnit, `plugin.yml` expansion, publishing and the engine jar. |
| `settings.gradle` | Includes the four modules and the foojay toolchain resolver. |
| `common/build.gradle` | Gson and BouncyCastle, both `compileOnly`; tests see them too. |
| `gradle.properties` | The project identity and `project-version`, the one version of every module. |
| `gradle/wrapper/gradle-wrapper.properties` | Gradle 9.9.4. |

## Rules

- No dependency is shaded. The server provides Gson, and `plugin.yml` lists every runtime library of the family, see [[0005-runtime-libraries-in-mclibs]]. BouncyCastle has the same version there and in `common/build.gradle`.
- Every dependency is public, so a build needs no credential. Publishing needs `GITHUB_ACTOR` and `GITHUB_TOKEN`, see [[release-workflows]].
- `project-version` changes only in a release.
