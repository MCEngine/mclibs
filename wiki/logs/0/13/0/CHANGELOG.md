# Changelog: 0.13.0

**Released:** 2026-12-26

Only the folder of MCLibs holds files now, and all plugins share one table of tokens.

## Added

- `/mclibs token set <platform> <global|project>` saves the token of GitHub, GitLab, Modrinth or another platform once for every plugin. MCLibs asks for the token after the command and stores it encrypted. `/mclibs token list` never shows one.
- `/mclibs files list|read|delete <plugin> [file]` shows the text files that plugins and their AI keep in the database.
- For developers: `PlatformTokens.find` and `LocalData.files`.

## Changed

- The AI saves the text files of a plugin in `plugins/MCLibs/local.db`. No file appears in the folder of that plugin.
- An old `config.yml` in the folder of a plugin is ignored, and the log says that you can delete it.

## Removed

- `version_check.token`, in the `config.yml` of MCLibs and in the settings of every plugin. Set the token again with `/mclibs token set github global`.
