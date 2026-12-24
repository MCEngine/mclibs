---
name: build-and-test
description: Builds and tests every MCLibs module and produces the server jar. Use before every commit that changes code or build files.
metadata:
  tags: agents/skill
  updated: "2026-12-24"
---

# Build and Test

1. Run every module's build and tests with the committed wrapper (Java 25; no credential, every dependency is public):
   ```bash
   ./gradlew build
   ```
2. Check that `platforms/engine/build/libs/MCLibs-{version}.jar` exists. `{version}` is `project-version` in `gradle.properties`.

One module's tests alone: `./gradlew :common:test`.
