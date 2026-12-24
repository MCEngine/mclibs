---
name: Runtime Libraries
description: MCLibs downloads the database drivers and the connection pool for every plugin of the family.
tags:
  - agents/history
date: 2026-12-24
related:
  - "[[0005-runtime-libraries-in-mclibs]]"
---

# Runtime Libraries

## Changes

- `plugin.yml` lists HikariCP, the SQLite, MySQL and PostgreSQL drivers and the MongoDB driver beside BouncyCastle, see [[0005-runtime-libraries-in-mclibs]].
- Every library is at its newest release. BouncyCastle 1.84 had known vulnerabilities and is now 1.87.
- Compiles against Minecraft 26.4 through build-logic 0.4.1. The wrapper is Gradle 9.9.4.
- Added the published skill `mclibs-use-runtime-libraries`.
- Released in 0.4.0.

## Verification

- `./gradlew build` passed.
- With the plugin loader of the Spigot 26.4 API, MCEconomy and MCIdentity without a `libraries` block opened SQLite, MySQL, PostgreSQL and MongoDB databases with the classes MCLibs loaded.
- Not run on a server.
