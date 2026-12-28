# The log of every plugin

Every plugin keeps two logs in the database of MCLibs:

- The **event log** says what happened: a purchase, a level, a menu, a failed database call. Kept 90 days.
- The **audit log** says who changed what: a setting, a balance, a price, a permission. Kept 365 days.

## Read a log

| Command | What it does |
|---|---|
| `/{command} log events [filters] [page]` | Shows the event log of the plugin, newest first. |
| `/{command} log audit [filters] [page]` | Shows the audit log. |
| `/mclibs log events` and `/mclibs log audit` | The same for all plugins together, with one more filter, `plugin:`. |
| `/mclibs log status` | Whether the database takes the entries, and how many wait. |

| Filter | Example |
|---|---|
| `player:` | `player:Steve`, what this player did and what was done to them |
| `type:` | `type:setting.changed` |
| `severity:` | `severity:warning`, warnings and everything worse |
| `since:` | `since:30m`, `since:12h`, `since:7d`. One day without it |
| `server:` | The id of one server, when many share the database |

Tab completes the filters. A plugin's log needs the node `{prefix}.log` that its page names, `/mclibs log` needs
`mcengine.mclibs.command.log`. Operators have them. With MCAgents and MCAgentsChat, whoever has the node can also ask the
AI, as in `/mceconomy ask who changed the balance of Steve yesterday?`

## What an entry says

The time, the plugin and its version, the server, what happened, how serious it is, who caused it (a player, the AI for a
player, the console, another plugin or the server itself), which player it concerns, and up to 32 details. Entries that
belong to one action, such as a command and the purchase it made, share an id.

Every plugin records, besides its own events:

- every use of its commands, with its result and duration
- every menu of it that a player opens
- every use of an AI tool, with its result and duration
- each changed setting with the old and the new value
- failed and slow database calls, and an hourly count of all calls
- each warning and error it writes to the console
- its start and stop

MCLibs adds joins, leaves, kicks, and an hourly line on memory, threads and tick rate.

Never recorded: chat, prompts to the AI, passwords, tokens, keys, network addresses, coordinates and the contents of items. A word
in a command that its tab completion does not offer appears as `?`.

## When the database is away

Entries wait in memory, then in `plugins/MCLibs/local.db`, and are stored once the database is back, also after a restart.
When both are full, the least important entries are dropped first and the log says how many.

## Settings

In `plugins/MCLibs/config.yml`:

| Key | Default | Meaning |
|---|---|---|
| `log.enabled` | `true` | `false` keeps no log at all. |
| `log.flush_seconds` | `5` | How long entries are collected before they are stored together. |
| `log.memory_entries` | `10000` | The most entries in memory. |
| `log.disk_entries` | `100000` | The most entries on the disk while the database is away. |
| `log.keep_days.events` | `90` | After how many days events are deleted. `0` keeps them for ever. |
| `log.keep_days.audit` | `365` | The same for the audit log. |

The log uses the database of MCLibs. With SQLite it has a file of its own, `plugins/MCLibs/log.db`. The central server needs
version 1.8.0 or newer. With an older one the entries wait on the disk of the server.
