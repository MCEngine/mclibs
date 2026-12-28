# Changelog: 0.13.1

**Released:** 2026-12-28

Players are told only about the commands they may use.

## Fixed

- `/mclibs` and its groups `settings`, `token` and `files` list only the commands the reader may use, and `/mclibs` is hidden from a player who may use none.
- The usage line of `/mclibs`, which the server prints to everyone, names no subcommand.
- `help` of a plugin that has no help of its own shows `version check` only to someone who may use it.

## Upgrading

Stop the server, replace the jar and start it. Permissions you set stay as they are.
