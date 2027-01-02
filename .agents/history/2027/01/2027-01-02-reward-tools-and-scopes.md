---
name: Reward Tools and Player Scopes
description: Added PlayerScopes and reward tool listing, and fixed blank setting values, version 0.16.0.
tags:
  - agents/history
date: 2027-01-02
---

# Reward Tools and Player Scopes

- `api.account.PlayerScopes`: which realm a player is in; MCRealm registers it.
- `AgentService#tools(category)` and `AgentTool.REWARD_CATEGORY`: tools another plugin may run later as a reward.
- `SettingValues.fit` keeps blank text for a new entry; it read as JSON null.
- `bukkit.agent.PluginIntroduction`: the AI introduction of a plugin, from its `plugin.yml`.
