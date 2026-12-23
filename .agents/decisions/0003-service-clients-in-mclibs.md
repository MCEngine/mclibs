---
name: 0003 Service Clients in MCLibs
description: The GitHub, GitLab and Discord clients live in MCLibs on one HTTP layer, with one contract for both Git hosts.
tags:
  - agents/decision
date: 2026-12-23
status: accepted
related:
  - "[[module-layout]]"
  - "[[shared-code-rules]]"
---

# 0003 Service Clients in MCLibs

## Context

`MCEngine/github`, `MCEngine/gitlab` and `MCEngine/discord` were separate libraries. The first two were line for line copies apart from names, each with its own JSON parser, and MCPackage had a third implementation with its own HTTP and JSON code. No plugin used the three libraries. The owner asked for them to move here and deletes the repositories.

## Decision

- One HTTP layer, `common.http` with `common.json`, taken from MCPackage.
- One contract, `GitHost`, for both Git hosts, instead of a class set per host.
- The Discord client keeps its API (`DiscordApi`, `DiscordMessage`, `DiscordConfig`, `DiscordCredential`). `java.util.logging.Logger` replaces its own logger interface, and a bot credential names its channel.
- BouncyCastle is a `libraries` entry of MCLibs, for the request signing MCRealm and MCMultiverse both carried.

## Alternatives

- Copy the three libraries unchanged: keeps two parsers and two copies of every Git class, and the Discord rate limiter overflowed so that it never sent a message.
- A module per service: more artifacts for code that shares one HTTP layer.

## Consequences

The packages and names differ from the old libraries; nothing depended on them. Servers download BouncyCastle once, when MCLibs loads. See [[module-layout]].
