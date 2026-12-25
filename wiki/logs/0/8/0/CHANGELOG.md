# Changelog: 0.8.0

**Released:** 2026-12-25

Helps plugins to unload empty worlds, and publishes its libraries under the name `mclibs`.

## Added

- `IdleWorlds` tells a plugin which loaded worlds had no player for a while. `LastPlace` brings a player back to the place they left, when the world was unloaded meanwhile.

## Changed

- The libraries are named `mclibs-api`, `mclibs-common` and `mclibs-bukkit`. The classes are the same. The old names `plugin-libs-*` end at 0.7.0.
- The repository moves to `MCEngine/mclibs`.

## Upgrading

Replace the jar and restart. Plugins built for older versions keep working. A plugin that you build yourself needs the new library names.
