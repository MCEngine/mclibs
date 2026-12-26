---
name: File Defaults
description: Markdown as the default file type of the AI, one subject per file, and saved settings for plugins.
tags:
  - agents/history
date: 2026-12-26
related:
  - "[[2026-12-26-file-tools]]"
---

# File Defaults

- `FileTools` gives a path without an ending `.md`, for reading, writing and deleting. A folder of that name is still listed first.
- The description of `{plugin}_change_file` tells the AI to keep one subject in each file. It is written here once, so no plugin repeats it.
- `PluginSettings.saved` is public. MCPackage reads the newest versions with it, which other servers may have changed.
- A path with another ending, such as `settings.key`, never falls back to reading the file: `FileToolsTest` caught this in the first Publish.
