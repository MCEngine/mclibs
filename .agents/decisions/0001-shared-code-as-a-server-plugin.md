---
name: 0001 Shared Code as a Server Plugin
description: Shared code ships as one installed plugin that others depend on, not as classes shaded into each jar.
tags:
  - agents/decision
date: 2026-12-22
status: accepted
related:
  - "[[shared-code-rules]]"
---

# 0001 Shared Code as a Server Plugin

## Context

The same classes (schedulers, AI tool adapters, agent settings, account schema) were copied into up to fifteen plugins.

## Decision

Ship them as MCLibs, a real server plugin. Dependent plugins compile against the published libraries with `compileOnly` and list `MCLibs` under `depend`.

## Alternatives

- Shade a library into each plugin: no extra jar to install, but each plugin loads its own copy, so types cannot cross between plugins and a fix needs a release of every plugin.

## Consequences

Servers must install MCLibs. Its public API has to stay compatible across versions: [[shared-code-rules]].
