---
name: Texts and Tokens
description: Text files of every plugin in the local database, and one table of platform tokens for all plugins.
tags:
  - agents/history
date: 2026-12-26
related:
  - "[[0011-no-files-in-the-plugins]]"
  - "[[0012-platform-tokens]]"
---

# Texts and Tokens

- `StoredFolder` and `LocalData.files` keep the text files of a plugin in `local.db`. The AI file tools use them, so they no longer write into the folder of a plugin.
- `/mclibs files list|read|delete` shows them to a person.
- `PluginSettings.load` ignores an old `config.yml` and warns about it.
- `PlatformTokens` and `/mclibs token` replace `version_check.token` in every plugin. `VersionReporter` reads the token off the game thread.
- `StoreKeys` writes names with dots as keys, once for both.
