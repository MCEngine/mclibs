# Changelog: 0.7.0

**Released:** 2026-12-25

Safer shared code: signed requests, safe item reading and encrypted database connections.

## Added

- A warning at start when Java has no post-quantum key exchange for HTTPS. Use Java 25.0.5 or newer.
- For developers: `StoredItems`, `MCLibsProvider.mysqlUrl` and `postgresqlUrl`,
  `AgentTool.needsConfirmation()`, and the skill `mclibs-store-items`.

## Fixed

- Every plugin signs its requests to the central server with ML-DSA-65 when it has an issued key. The key
  itself is no longer sent, and an address without `https` is refused, except on this machine.
- A task for a player who left and joined again no longer runs on the old player, which could lose or
  double items.
- A server that stops answering in the middle of an answer no longer blocks a plugin for ever, and an
  answer that is too large is refused.
- A plugin is only downloaded over `https`.

## Upgrading

Replace the jar and restart. Use an issued key of the central server in place of the master key.
