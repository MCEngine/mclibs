# Changelog: 0.12.0

**Released:** 2026-12-26

Files the AI writes are Markdown when nobody names a type, and each holds one subject.

## Changed

- When a player asks the AI to write a file without naming its type, the file ends in `.md`.
- The AI keeps one subject in each file, such as one plugin or one player. This counts for the file tools of every plugin.

## Added

- For developers: `PluginSettings.saved` reads the settings from the database again, with what another server changed.
