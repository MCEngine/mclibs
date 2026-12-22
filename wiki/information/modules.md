# What each module offers

## api

Pure Java. Contracts and small records only.

| Type | Use |
|---|---|
| `Account`, `AccountTypes` | The key of an account: a type such as `player`, and a UUID. |
| `AgentService` | The AI provider. MCAgents implements it. |
| `AgentTool`, `ToolCaller` | A tool an AI can call, and the account it is called for. |
| `AgentRequest`, `AgentReply`, `ChatTurn` | One request to an agent, its answer, and earlier messages. |
| `AgentCredential` | The model a caller runs on, and whether they have a key. |
| `AgentsSettings`, `Modality` | A plugin's own `agents` settings, where `global` means "what MCAgents uses". |
| `PromptLibrary`, `SavedPrompt` | The saved prompts of the server and of each account. |

## common

Pure Java. Uses the Gson that every supported server ships.

| Type | Use |
|---|---|
| `SharedAccounts` | Creates the `accounts` table that plugins on one database share, and adds accounts to it. |
| `CentralHttpClient`, `CentralServerException` | Calls the MCEngine central server. A refused call fails its future. |
| `ToolArguments` | Reads the arguments an AI passed to a tool. |
| `SkinTexture` | Reads and writes the Base64 texture value of a player head. |
| `ErrorText` | Turns an error into one readable line. |

## bukkit

| Type | Use |
|---|---|
| `PlatformSchedulers`, `PlatformScheduler`, `PlatformTask` | Runs work on the right thread of Spigot, Paper and Folia. |
| `AgentServices` | Finds the running AI provider and registers a plugin's tools. |
| `AgentsConfig` | Reads the `agents` block of a `config.yml`. |
| `SkullTextures` | Puts textures on player heads and reads them back. |
| `Messages` | Sends chat messages behind a plugin's name. |

### Scheduler rules

- The `run` methods always queue the task. Opening an inventory from a click event needs that.
- The `execute` methods run the task at once when the current thread already owns the
  player, the location or the global state. Saving a player who is leaving needs that.
- A task for an entity does not run once the entity is gone. Pass a `retired` task to do
  something instead.
