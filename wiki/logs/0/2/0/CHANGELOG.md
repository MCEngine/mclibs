# Changelog: 0.2.0

**Released:** 2026-12-23

MCLibs now includes the GitHub, GitLab and Discord clients, which were libraries of their
own, and more code that plugins used to carry separately.

## Added

- GitHub and GitLab behind one interface, `GitHost`: search, releases, tags, files,
  downloads and rate limits.
- `DiscordApi`: messages to a channel through a webhook or a bot, without blocking.
- HTTP, JSON and version helpers: `RestClient`, `HttpTransport`, `Json` and
  `VersionComparator`.
- Signing of central server requests, the central server settings, and access rules for
  worlds and realms.

## Changed

- The server downloads BouncyCastle when MCLibs loads. The server needs internet access the
  first time.

## Fixed

These problems were in the old libraries:

- The Discord client never sent a message, and did not report messages it dropped.
- The GitHub and GitLab clients sent the access token to other sites that an answer linked
  to.

## Upgrading

Replace the jar and restart. Plugins built for 0.1.0 keep working. A plugin that used
`MCEngine/github`, `MCEngine/gitlab` or `MCEngine/discord` must move to the classes in
MCLibs, which have new names and packages.
