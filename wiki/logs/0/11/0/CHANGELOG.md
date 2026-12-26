# Changelog: 0.11.0

**Released:** 2026-12-26

The AI can work with the text files of a plugin, for operators and for players who are allowed to.

## Added

- **File tools:** every plugin with `ask` and `chat` lets the AI read and change text files in the folder of that plugin, and nowhere else. A change is confirmed first.
- Only operators and players with the node `{plugin command node}.files` have these tools. For everyone else they are not sent to the AI, so they cost no tokens.
- The AI never reaches a key, a database or a program, so nobody can use it to put code on the server.
- For developers: `PluginFolder`, `DiskFolder.folders` and the skill `mclibs-use-files`.
