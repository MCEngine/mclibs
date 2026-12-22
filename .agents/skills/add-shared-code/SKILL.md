---
name: add-shared-code
description: Moves code that several plugins duplicate into MCLibs. Use when the same class or logic exists in two or more dependent plugins.
metadata:
  tags: agents/skill
  updated: "2026-12-22"
---

# Add Shared Code

1. Check that it belongs here: [Shared Code Rules](../../architecture/shared-code-rules.md).
2. Compare every copy. Where they behave differently, find out which callers need which behaviour, and offer both or fix the wrong one. Never pick one silently.
3. Choose the lowest module that can hold it: [Module Layout](../../architecture/module-layout.md).
4. Write it with one responsibility per class. Keep everything but the entry point package-private.
5. Add a test in the same module.
6. Add the type to `wiki/information/modules.md`.
7. Build: [Build and Test](../build-and-test/SKILL.md).
