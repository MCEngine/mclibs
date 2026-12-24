# Changelog: 0.5.1

**Released:** 2026-12-24

This release only changes how MCLibs is built. It works as before.

## Changed

- The plugin class and the scheduler for Folia are now part of the `bukkit` library, which other
  plugins compile against. Nothing they use has changed.
- The `platforms/engine` module is gone.

## Upgrading

Replace the jar and restart. Data, configuration, commands and permissions did not change.
