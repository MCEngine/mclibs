# Changelog: 0.15.0

**Released:** 2027-01-01

One place for the AI models of every plugin, and no `settings.yml` anywhere.

## Changed

- The AI key and the model for each of the nine kinds of AI work are settings of MCLibs, shared by every plugin: `/mclibs settings set MCLibs agents.text <model>`.
- For developers: `PluginSettings.load(plugin, defaults)` takes the defaults as YAML text from your code, and `AgentsConfig.shared()` replaces `AgentsConfig.read`.

## Upgrading

Stop the server, replace the jar and update every MCEngine plugin at the same time. A plugin built for 0.14.0 does not start with 0.15.0. Models you set for one plugin no longer count, so set them once for MCLibs.
