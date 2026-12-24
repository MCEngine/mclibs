# Changelog: 0.3.0

**Released:** 2026-12-24

MCLibs now has one API file, `MCLibsProvider`, and skills that show plugin developers how to use
it.

## Added

- `MCLibsProvider` in `common`: one entry to GitHub, GitLab, Discord, the central server, the
  shared `accounts` table, version comparison, JSON, hashes, head textures, error text and AI
  tool arguments.
- Skills for plugin developers, one for each job, in the `skills` folder.

## Upgrading

Replace the jar and restart. Nothing was removed or changed, so plugins built for 0.1.0 or 0.2.0
keep working.
