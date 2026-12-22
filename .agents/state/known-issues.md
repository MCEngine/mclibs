---
name: Known Issues
description: Known bugs, limitations and technical debt currently present in the repository.
tags:
  - agents/state
updated: 2026-12-22
---

# Known Issues

## The Folia scheduler has no automated test ^folia-untested

- **Where:** `platforms/engine/src/main/java/io/github/mcengine/mclibs/engine/FoliaPlatformScheduler.java`
- **Symptom:** a wrong region or global scheduler call would only show on a running Folia server.
- **Evidence:** [[platform-scheduling]]
