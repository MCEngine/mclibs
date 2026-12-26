---
name: 0010 Unique Account Names
description: Accounts are stored by type and UUID, and found by a unique name in a shared table.
tags:
  - agents/decision
date: 2026-12-26
status: accepted
related:
  - "[[0004-one-api-file]]"
---

# 0010 Unique Account Names

## Context

Players, clans, guilds and parties own inventories and ender chests. People look for them by name, never by UUID.

## Decision

- Data stays keyed by `account_type` and `account_uuid`. The name is for searching only.
- `account_names` is one more shared table, owned by `common.sql.AccountNameTable`. A name is unique within its type: `a-z`, `0-9` and single `-`, at most 32 characters. A player has their Minecraft name in lower case.
- `api.account.AccountInventories` is the contract between a plugin that has accounts, such as MCParty, and the one that stores their items, MCMultiverse or MCRealm. The storing plugin registers it with Bukkit's services manager.

## Consequences

- A plugin gives its accounts storage without compiling against MCMultiverse or MCRealm.
- Who deletes an account frees its name in the same step.
