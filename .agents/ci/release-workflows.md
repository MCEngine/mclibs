---
name: Release Workflows
description: The Publish and Release GitHub Actions workflows of MCLibs and what triggers each.
tags:
  - agents/domain
source-paths:
  - .github/workflows/publish.yml
  - .github/workflows/release.yml
updated: 2026-12-22
---

# Release Workflows

Both workflows are thin callers of the shared `MCEngine/actions` workflows at `master`.

| File | Trigger | Does |
|------|---------|------|
| `.github/workflows/publish.yml` | A merged pull request from `release/{version}` into `master`, or `workflow_dispatch` | Builds, tests, publishes the libraries, then tags `v{version}`. Skips when the tag exists |
| `.github/workflows/release.yml` | A completed `Publish` run on `release/**` or `master`, or `workflow_dispatch` with an optional `tag` | Builds `MCLibs-{version}.jar` and attaches it to a GitHub release whose notes are the changelog |

## Rules

- `project-version` in `gradle.properties` is the only version. It changes only in a `release/{version}` pull request with the same `{version}`: [Release a Version](../skills/release-a-version/SKILL.md).
- Release notes are `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md`.
- Dependent plugins resolve the libraries from GitHub Packages, so a version must be published here before their builds can use it.
