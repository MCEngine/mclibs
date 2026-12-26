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

### By hand

Write only the settings you want to change into a new file `plugins/{Plugin}/config.yml`, and restart the server.
The plugin moves them into the database and renames the file to `config.yml.moved`. Delete that file when it held a
password. The file `settings.yml` inside the jar of the plugin lists every setting with an explanation.

A `config.yml` from an older version moves the same way, once, at the first start.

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

## Problems

| Message | What to do |
|---|---|
| The settings of the plugins cannot be read, so they will not start | The reason follows in the same line, mostly a wrong address or password in `plugins/MCLibs/config.yml`. |
| another server made this database | Copy `settings.key` from a server that already uses it. |
| This plugin cannot use the database type of MCLibs | The plugin keeps its data in its own database. Nothing is wrong. |
| The secret setting cannot be read with the settings.key of this server | The value was saved with another key. Type it again. |
