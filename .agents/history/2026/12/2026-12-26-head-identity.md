---
name: Head Identity
description: Two heads made from the same texture are equal now, because their owner id comes from the skin address.
tags:
  - agents/history
date: 2026-12-26
---

# Head Identity

- `SkullTextures` gave every head a random owner id. Two heads with the same skin were never equal, did not stack, and the client loaded the skin for each one.
- The id is made from the skin address now, in `profileId`.
- Rule: heads that already exist keep their old id. Code that must know its own item reads a tag, not `isSimilar`.

Checked: `./gradlew build` passes. Not run on a live server.
