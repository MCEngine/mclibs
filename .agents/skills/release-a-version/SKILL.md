---
name: release-a-version
description: Ships a new MCLibs version through a release branch, the changelog and the Publish and Release workflows. Use when the owner approves a release.
metadata:
  tags: agents/skill
  updated: "2026-12-24"
---

# Release a Version

1. Choose the version and get the owner's approval. Additions raise the minor or patch number. A removed or changed public signature is breaking: it needs a major version, or a minor one while the major is `0`.
2. Branch `release/{version}` and set `project-version` in `gradle.properties`. It is the only version carrier.
3. Add `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md`. It becomes the release notes.
4. Update `.agents/state/project-status.md`, close the open work item and complete the history entry.
5. Set the version in the Gradle coordinates of every `skills/*/SKILL.md`.
6. Run `./gradlew build`.
7. Open the pull request `Release {version}` into `master`. Its merge runs `publish.yml`, which builds, tests, publishes the libraries to GitHub Packages and tags `v{version}`; `release.yml` then creates the GitHub release with the jar. Both only call the shared `MCEngine/actions` workflows.

Done when the `v{version}` GitHub release has `MCLibs-{version}.jar`. When Publish fails, no tag exists: fix the cause and run `publish.yml` by `workflow_dispatch` on `master`. Dependent plugins can build against the version only after it is published.
