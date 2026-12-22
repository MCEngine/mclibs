---
name: release-a-version
description: Ships a new MCLibs version through a release branch, the changelog and the Publish and Release workflows. Use when the owner approves a release.
metadata:
  tags: agents/skill
  updated: "2026-12-22"
---

# Release a Version

1. Choose the version by [Shared Code Rules](../../architecture/shared-code-rules.md) and get the owner's approval.
2. Branch `release/{version}` and set `project-version` in `gradle.properties`.
3. Add `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md`.
4. Update `.agents/state/project-status.md`, close the open work item and complete the history entry.
5. Build: [Build and Test](../build-and-test/SKILL.md).
6. Open the pull request `Release {version}` into `master`. Its merge starts Publish, then Release: [Release Workflows](../../ci/release-workflows.md).

Done when the `v{version}` GitHub release has `MCLibs-{version}.jar`. When Publish fails, no tag exists: fix the cause and run `publish.yml` by `workflow_dispatch` on `master`.
