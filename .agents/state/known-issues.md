---
name: Known Issues
description: Known bugs, limitations and technical debt currently present in the repository.
tags:
  - agents/state
updated: 2026-12-24
---

# Known Issues

## The Folia scheduler has no automated test ^folia-untested

- **Where:** `bukkit/src/main/java/io/github/mcengine/mclibs/bukkit/scheduler/FoliaPlatformScheduler.java`
- **Symptom:** a wrong region or global scheduler call would only show on a running Folia server.
- **Evidence:** [[platform-scheduling]]

## GitHub, GitLab and Discord clients are tested against fakes only ^clients-untested

- **Where:** `common/src/main/java/io/github/mcengine/mclibs/common/git/`, `common/src/main/java/io/github/mcengine/mclibs/common/discord/`
- **Symptom:** a change in a service's real answers would not show in the tests.
- **Evidence:** [[2026-12-23-git-and-discord|Git and Discord]]
