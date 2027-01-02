# Changelog: 0.16.0

**Released:** 2027-01-02

## Added

- For developers: `PlayerScopes`, which MCRealm implements, and `AgentService#tools` with the `reward` tool category.
- For developers: `PluginIntroduction`, which tells the AI which plugin a conversation is about.
- The audit log records the path of every file the AI writes or deletes.

## Fixed

- The AI tool that changes a setting no longer fails with "A value is missing" when it adds an entry with an empty value.

## Upgrading

Stop the server and replace the jar. Nothing else changes.
