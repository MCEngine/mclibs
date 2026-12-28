# Settings of every plugin

MCLibs keeps the settings of all plugins that use it in one database. The plugins have no `config.yml`.

Without any setup this is a SQLite file, `plugins/MCLibs/settings.db`, and everything runs on its defaults.

## Change a setting

With MCAgents and MCAgentsChat installed, tell the AI. Operators may do it, and players with the node
`{plugin}.settings` of that plugin:

```
/mcrealm chat save every 10 minutes
/mceconomy ask which currencies can players send to each other?
```

The AI shows what a setting does and asks you before it saves. The change counts after a restart of the server.
MCAgentsChat, MCLog and MCPackage also have a `reload` subcommand.

### Passwords, tokens and keys

The AI never gets a credential. When one is needed, it asks you to type it in the chat or in the console. Your next
line goes straight into the database, encrypted. No player, no log and no AI sees it, and the AI only hears whether it
was saved. Type `cancel` to stop.

### By command

No AI is needed. The console and everyone with the node `mcengine.mclibs.command.settings` (operators) can use:

| Command | What it does |
|---|---|
| `/mclibs settings get <plugin> [setting]` | Shows every setting with an explanation, or one of them in full. |
| `/mclibs settings set <plugin> <setting> <value>` | Saves a value. A list or a block is JSON, such as `["a", "b"]`. |
| `/mclibs settings secret <plugin> <setting>` | Asks for a password, token or key. Type it as your next message. |
| `/mclibs settings reset <plugin> <setting>` | Goes back to the default. |
| `/mclibs settings remove <plugin> <entry>` | Removes an entry of a block, such as one currency. `reset` brings a default back. |

Tab completes the plugins and the settings. Never put a password into `set`: the command refuses it, because the server
writes commands into its log.

```
/mclibs settings set MCRealm worlds.unload_after_minutes 10
/mclibs settings secret MCRealm central_server.token
```

No plugin reads a `config.yml` of its own. When MCLibs finds an old one, it ignores it and says in the log that you can
delete it.

## Tokens of GitHub, GitLab and other platforms

One table holds the tokens for all plugins. MCPackage downloads with them, and the version check of every plugin reads
private repositories with them:

| Platform | Type | Token |
|---|---|---|
| `github` | `global` | Counts for every project on GitHub. |
| `github` | `MCEngine/repoA` | Counts for this repository only. |
| `modrinth` | the project id | Counts for this project only. |

The token of a project wins over `global`. Upper and lower case make no difference.

| Command | What it does |
|---|---|
| `/mclibs token list` | Shows what there are tokens for, never the tokens. |
| `/mclibs token set <platform> <global\|project>` | Asks for the token. Type it as your next message, not in the command. |
| `/mclibs token remove <platform> <global\|project>` | Removes it. |

They need the node `mcengine.mclibs.command.token` (operators). The tokens are encrypted, and all servers that share the
database use them. Without one, the version check still reads the environment variables `GITHUB_TOKEN` and
`GITLAB_TOKEN`.

## Share settings between servers

`plugins/MCLibs/config.yml` is the only configuration file. Set the database there on every server:

```yaml
database:
  type: postgresql
  postgresql:
    host: db.example.com
    port: 5432
    database: network
    username: minecraft
    password: "..."
    ssl: true
```

| Type | Notes |
|---|---|
| `sqlite` | The default. One server. |
| `mysql` | Also for MariaDB. |
| `postgresql` | |
| `mongodb` | |
| `central` | The MCEngine central server, version 1.2.0 or newer. Fill in `central_server`. |

Every server with the same database then has the same settings. The plugins keep their data in it too: a plugin
uses this database unless you gave it a `database.type` of its own, or it does not support the type. Its log says so
in that case.

A new database starts empty. MCLibs and each plugin create their tables, and nothing is copied from SQLite.

### The key

Passwords and tokens are encrypted with AES-256-GCM, which also holds against quantum computers. The key is the file
`plugins/MCLibs/settings.key`. MCLibs makes it when it is missing.

Servers that share a database need the same key:

1. Start the first server. It makes the key and the tables.
2. Copy its `settings.key` into the `plugins/MCLibs/` folder of every other server.
3. Start the others.

A server without the right key refuses to start its plugins and says which file to copy. Keep a copy of the key in a
safe place. Without it the saved passwords and tokens are lost, and you have to type them again.

## Settings of one server only

A few settings differ on each server, such as the public address of a server in a MCRealm network. Write them under
`local` in `plugins/MCLibs/config.yml`, by plugin name. They win over the database:

```yaml
local:
  MCRealm:
    instance:
      public_host: play.example.com
```

## Data of one server only

`plugins/MCLibs/local.db` holds what belongs to one server: items that wait until the shared database is back, the name
of the server in the network, or which plugins MCPackage installed. Do not copy it to another server, and do not delete it
while the shared database is away.

It also holds the text files that the AI writes for a plugin, such as notes and reports. Nothing appears in the folder
of that plugin. Read them with these commands, which need the node `mcengine.mclibs.command.files` (operators):

| Command | What it does |
|---|---|
| `/mclibs files list <plugin>` | Shows the names of the files. |
| `/mclibs files read <plugin> <file>` | Shows a file. |
| `/mclibs files delete <plugin> <file>` | Deletes a file. |

## Which files there are on the disk

Only `plugins/MCLibs/` holds files: `config.yml`, `settings.key` and the databases of MCLibs, one of them for [the logs](logs.md). Another plugin has a folder
only when it keeps its data in a SQLite database of its own, which is then the one `.db` file in it. A plugin that has to
hand real files to the server, such as MCPackage with its jars, keeps them in a folder below `plugins/MCLibs/`.

## Problems

| Message | What to do |
|---|---|
| The settings of the plugins cannot be read, so they will not start | The reason follows in the same line, mostly a wrong address or password in `plugins/MCLibs/config.yml`. |
| another server made this database | Copy `settings.key` from a server that already uses it. |
| This plugin cannot use the database type of MCLibs | The plugin keeps its data in its own database. Nothing is wrong. |
| The secret setting cannot be read with the settings.key of this server | The value was saved with another key. Type it again. |
