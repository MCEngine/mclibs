# Changelog: 0.5.0

**Released:** 2026-12-24

MCLibs can tell you when a newer version of a plugin exists.

## Added

- Every plugin that uses MCLibs can check its own version against the tags of its repository on
  GitHub or GitLab, once when the server starts and with a `version check` command.
- MCLibs checks itself too: `/mclibs version check`, with the permission
  `mcengine.mclibs.command.version` (operators by default).
- For developers: `MCLibsGitProvider`, the one entry to GitHub, GitLab and version checks, and a
  skill that shows how to add the check to a plugin.
- For developers: `AgentAccess`, the AI model and key a plugin runs on.

## Changed

- For developers: `GitHost` and its records are in the `api` module, in `api.git`. `GitHubHost` and
  `GitLabHost` have a package each. `gitHub` and `gitLab` moved from `MCLibsProvider` to
  `MCLibsGitProvider`. `latestVersion` replaces `latestTag` and `hasNewerTag`, and `download` gives
  the bytes of the file.

## Upgrading

Replace the jar and restart. MCPackage 0.15.0 and older do not work with this version: update
MCPackage to 0.16.0 at the same time. The other plugins keep working.
