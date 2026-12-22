---
name: build-and-test
description: Builds and tests every MCLibs module and produces the server jar. Use before every commit that changes code or build files.
metadata:
  tags: agents/skill
  updated: "2026-12-22"
---

# Build and Test

1. Run every module's build and tests:
   ```bash
   ./gradlew build
   ```
2. Check that `platforms/engine/build/libs/MCLibs-{version}.jar` exists.
3. To test a change inside a dependent plugin, publish it locally and add `mavenLocal()` to that plugin's build for the test only:
   ```bash
   ./gradlew publishToMavenLocal
   ```

One module's tests alone: `./gradlew :common:test`. No credential is needed: every dependency is public.
