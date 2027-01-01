# Use MCLibs in a plugin

MCLibs is a normal server plugin. Your plugin compiles against it, and the server provides
it at run time.

## 1. Add the dependency

With the [MCEngine Gradle plugin](https://github.com/MCEngine/gradle-plugin), name the
repository in the root `build.gradle`:

```groovy
mcengineBuild {
    pluginName = 'ExamplePlugin'
    packageRepositories = ['MCEngine/mclibs']
}
```

Then add the modules you need. `bukkit` brings `common` and `api` with it, and `common`
brings `api`:

```groovy
dependencies {
    compileOnly 'io.github.mcengine:mclibs-bukkit:{version}'
}
```

GitHub Packages asks for a login even for public packages. Set `GITHUB_ACTOR` and
`GITHUB_TOKEN`; the token needs `read:packages`.

Never shade MCLibs. Two copies of its classes do not recognise each other, so tools and
services would not reach the other plugins.

## 2. Declare it in plugin.yml

```yaml
depend: [MCLibs]
```

MCLibs 0.4.0 and newer also bring the runtime libraries: HikariCP, the SQLite, MySQL and
PostgreSQL drivers, the MongoDB driver and BouncyCastle. Your plugin can use them without a
`libraries` block of its own.

## 3. Use it

The services of `common` start at `MCLibsProvider`, such as `MCLibsProvider.isNewerVersion("1.10", "1.9")`.
Its Javadoc lists every function.

Create the scheduler once, in `onEnable`, and keep it:

```java
PlatformScheduler scheduler = PlatformSchedulers.create(this);
scheduler.runForEntity(player, () -> player.openInventory(menu));
```

Hand your AI tools to MCAgents. Without MCAgents this logs one line and does nothing:

```java
AgentServices.register(this, List.of(new ExampleTool()));
```

Ask an agent something:

```java
AgentServices.find(this).ifPresent(agents -> agents
        .send(AgentRequest.of(ToolCaller.SERVER, agents.model(Modality.TEXT), "Say hello"))
        .thenAccept(reply -> getLogger().info(reply.content())));
```

Look the agent service up each time you use it. It is missing while MCAgents is not
installed, switched off or reloading.

Tell the server owner when a newer version of your plugin exists. `plugin.yml` holds the version, which
Gradle writes, and the repository on github.com or gitlab.com:

```yaml
version: ${version}
website: https://github.com/ExampleOrg/example-plugin
```

Then one call in `onEnable`, after the command has its executor, checks once per server start and adds
`/example version check`:

```java
PluginVersions.enable(this, "example", "example.command.version");
```

A private repository needs a token. The server owner sets it once for all plugins with
`/mclibs token set github <global|owner/repository>`, or in the environment variable `GITHUB_TOKEN` or `GITLAB_TOKEN`.

Keep your settings in the database of MCLibs. Declare the defaults with their comments in your code, as YAML
text, and load them first in `onEnable`. After that `getConfig()` holds them:

```java
PluginSettings.load(this, Defaults.YAML);
```

The AI key and the model for each kind of AI work are settings of MCLibs, set once for every plugin, such as
`/mclibs settings set MCLibs agents.text openrouter/free`. Read them with `AgentsConfig`.

Let people ask the AI about your plugin. One call after the one for the version check adds `/example ask` and
`/example chat`, and tools that change your settings and the text files it keeps for your plugin in the database. `plugin.yml` needs the nodes
`example.command.ask`, `example.command.chat`, `example.command.settings` and `example.command.files`. A tool is
sent to the AI only for a player who may use it, so it costs the others no tokens:

```java
AgentCommands.enable(this, "example", "example.command");
```

`MCLibsGitProvider` is the entry to everything else on GitHub and GitLab, such as releases and files.

Send a message to a Discord channel. Keep one sender, and close it in `onDisable`:

```java
DiscordApi discord = MCLibsProvider.discord(new DiscordCredential.Webhook(id, token), getLogger());
discord.sendMessage("The server has started.");
```
