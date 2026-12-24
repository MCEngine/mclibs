# Use MCLibs in a plugin

MCLibs is a normal server plugin. Your plugin compiles against it, and the server provides
it at run time.

## 1. Add the dependency

With the [MCEngine Gradle plugin](https://github.com/MCEngine/gradle-plugin), name the
repository in the root `build.gradle`:

```groovy
mcengineBuild {
    pluginName = 'ExamplePlugin'
    packageRepositories = ['MCEngine/plugin-libs']
}
```

Then add the modules you need. `bukkit` brings `common` and `api` with it, and `common`
brings `api`:

```groovy
dependencies {
    compileOnly 'io.github.mcengine:plugin-libs-bukkit:{version}'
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

A private repository needs a token in `version_check.token` of your `config.yml`, or in the environment
variable `GITHUB_TOKEN` or `GITLAB_TOKEN`.

`MCLibsGitProvider` is the entry to everything else on GitHub and GitLab, such as releases and files.

Send a message to a Discord channel. Keep one sender, and close it in `onDisable`:

```java
DiscordApi discord = MCLibsProvider.discord(new DiscordCredential.Webhook(id, token), getLogger());
discord.sendMessage("The server has started.");
```
