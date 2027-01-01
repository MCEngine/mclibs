# What each module offers

## api

Pure Java. Contracts and small records only.

| Type | Use |
|---|---|
| `Account`, `AccountTypes` | The key of an account: a type such as `player`, and a UUID. |
| `AccountInventories`, `NamedAccount`, `AccountPages` | Inventories and ender chests of any account, such as a party. MCMultiverse and MCRealm implement it. |
| `AccountNames`, `AccountNameTakenException` | The unique name people find an account by. |
| `AgentService` | The AI provider. MCAgents implements it. |
| `AgentTool`, `ToolCaller` | A tool an AI can call, and the account it is called for. |
| `AgentRequest`, `AgentReply`, `ChatTurn` | One request to an agent, its answer, and earlier messages. |
| `AgentCredential` | The model a caller runs on, and whether they have a key. |
| `AgentsSettings`, `Modality` | A plugin's own `agents` settings, where `global` means "what MCAgents uses". |
| `AgentAccess` | The model and key a plugin runs on, with `global` already resolved. |
| `DiskAccess`, `DiskFolder` | Files in `plugins/{name}/` of the plugin that asks. MCAgents runs it, and any plugin may use it. |
| `PluginFolder` (in `common`) | One folder that no path leaves. |
| `GitHost` | Reads repositories, tags, releases and files. GitHub and GitLab both implement it. |
| `GitRepository`, `GitTag`, `GitRelease`, `GitAsset`, `GitRateLimit` | What a `GitHost` answers with. |
| `GitPlatform`, `GitAddress` | github.com or gitlab.com, and a repository on it. |
| `VersionCheck` | The installed version, the newest one, and whether to update. |
| `PromptLibrary`, `SavedPrompt` | The saved prompts of the server and of each account. |
| `AccessRule`, `AccessRuleKind` | A rule on a world or realm: require a membership, or allow or deny one account. |
| `AccessDecision`, `AccessOutcome` | Whether an account may enter, and why. |
| `Membership`, `MembershipTypes` | A membership an account holds, and how membership types are written. |

## common

Pure Java. Uses the Gson that every supported server ships, and BouncyCastle, which the server
downloads for MCLibs.

| Type | Use |
|---|---|
| `MCLibsProvider` | The one entry to the services below. Each function is static and documented there. |
| `MCLibsGitProvider` | The one entry to GitHub, GitLab and the version check. |
| `SharedAccounts` | Creates the `accounts` table that plugins on one database share, and adds accounts to it. |
| `AccountNameTable`, `CentralAccountNames` | Keeps the unique account names, in SQL or on the central server. |
| `AccountLookup` | Turns a typed name into an account, with a message when there is none. |
| `LocalStore` | The texts one plugin keeps on this server. |
| `PluginLog`, `LogDraft`, `ChangeDescriber` | Records what happens in a plugin, and every change of its storage. |
| `LogContext` | Remembers who acts, also on another thread. |
| `SettingsStore`, `SettingsCipher` | Keeps the settings of every plugin, and encrypts the credentials among them. |
| `JdbcUrls` | Builds the address of a MySQL or PostgreSQL server, encrypted when the server can. |
| `CentralHttpClient`, `CentralServerException` | Calls the MCEngine central server over HTTPS, and signs each request when the key is an issued one. A refused call fails its future. |
| `CentralCredentials`, `CentralCredential`, `BearerCredential`, `MlDsaCredential` | Proves who sends a central request, with the master key or with an issued key that signs it. |
| `MlDsaKey`, `SignedMessage`, `Sha256` | The parts of a signed request. |
| `CentralEndpoint`, `CentralUrlPolicy`, `ConfigOrEnv` | Reads the central address and key from the configuration or the environment, and refuses to send a key without HTTPS. |
| `GitHubHost`, `GitLabHost` | The two hosts behind `GitHost`. |
| `VersionTags` | Finds the newest version among the tags of a repository. |
| `DiscordApi`, `DiscordConfig`, `DiscordCredential` | Sends messages to a Discord channel through a webhook or a bot, in the background. |
| `DiscordMessage`, `AllowedMentions`, `DiscordSendResult` | A message, whom it may mention, and what became of it. |
| `RestClient`, `HttpStatusException` | Reads a REST API, and gives its token to that API only. |
| `HttpTransport`, `JdkHttpTransport`, `HttpCall`, `HttpResult` | One HTTP request and its answer, without blocking. |
| `Json`, `JsonNode` | Reads and writes JSON, and reads missing parts as empty. |
| `VersionComparator` | Orders version names, such as `v1.10` after `1.9`. |
| `FunctionTool` | An AI tool made of its texts and one function. |
| `ToolArguments` | Reads the arguments an AI passed to a tool. |
| `SkinTexture` | Reads and writes the Base64 texture value of a player head. |
| `ErrorText` | Turns an error into one readable line. |

### GitHub and GitLab

- Something that does not exist is an empty result. Any other refusal fails the future.
- `latestVersion` picks the highest version, not the newest date or the host's first tag. It removes
  the `v` and leaves out unfinished versions such as `v2.0.0-beta`.
- The access token is sent to the host only, not to other sites its answers link to.

### Discord

- Sending never waits. A message that does not fit in the queue pushes out the oldest one.
- Every message reports what became of it: sent, dropped or failed.
- Mentions do nothing unless the message allows them.
- Rate limits are waited out. Close the sender when the plugin is disabled.

## bukkit

| Type | Use |
|---|---|
| `PluginVersions` | Gives a plugin its version check at the first start and its `version check` command. |
| `PlatformSchedulers`, `PlatformScheduler`, `PlatformTask` | Runs work on the right thread of Spigot, Paper and Folia. |
| `ServerType` | Tells whether the server is Spigot, Paper or Folia. |
| `AgentServices` | Finds the running AI provider and registers a plugin's tools. |
| `AgentCommands`, `AgentChat` | Adds `ask` and `chat` to the command of a plugin, and the contract of the chat behind them. |
| `PluginSettings` | Reads and changes the settings of a plugin in the database. |
| `LocalData` | The database of one server, for what must work while the shared one is away, and the text files of a plugin. |
| `PluginLogs` | Gives a plugin its event log and audit log, with the `log` command, and reads them. |
| `PlatformTokens` | The tokens of GitHub, GitLab, Modrinth and other platforms, once for every plugin. |
| `SecretQuestion` | Asks a person for a password or key that no AI and no other player sees. |
| `ItemSlots` | Puts items into an array of slots, such as a stored page. |
| `AgentsConfig` | Reads the AI key and models that every plugin shares. |
| `SkullTextures` | Puts textures on player heads and reads them back. |
| `StoredItems` | Turns items into compressed text for a database, and reads it back without creating foreign classes. |
| `IdleWorlds` | Tells a plugin which loaded worlds had no player for a while, so it can unload them. |
| `LastPlace` | Remembers where a player left, to bring them back when the world was unloaded meanwhile. |
| `Messages` | Sends chat messages behind a plugin's name. |
| `CentralSettings` | Reads the `central` block of the settings. |

### Scheduler rules

- The `run` methods always queue the task. Opening an inventory from a click event needs that.
- The `execute` methods run the task at once when the current thread already owns the
  player, the location or the global state. Saving a player who is leaving needs that.
- A task for an entity does not run once the entity is gone. Pass a `retired` task to do
  something instead. A player who left is gone, also when they joined again.
