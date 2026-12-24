# Changelog: 0.4.0

**Released:** 2026-12-24

MCLibs brings the runtime libraries for every plugin, and supports Minecraft 26.4.

## Added

- The server downloads the database drivers for SQLite, MySQL, PostgreSQL and MongoDB and the
  HikariCP connection pool through MCLibs. Plugins that need MCLibs use them from there.
- A skill for plugin developers about these libraries.

## Changed

- Every library is at its newest release. The old BouncyCastle version had known
  vulnerabilities.
- Built and tested against the Minecraft 26.4 API. 26.3 still works. Folia has no 26.4 version yet.

## Upgrading

Replace the jar and restart. The server needs internet access on the first start to download the
libraries. Older plugins keep working. The next versions of the other plugins need MCLibs 0.4.0.
