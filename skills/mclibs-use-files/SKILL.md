---
name: mclibs-use-files
description: Lets another plugin read, write, list and delete text files in its own folder in plugins/ through the DiskAccess service, which no path can leave. Use it when your plugin needs a file that a person edits, and not for settings or data.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-26"
---

# Use Files in Your Own Folder

`DiskAccess` opens the folder `plugins/{your plugin}/` for the plugin that asks. A path that leads out of it, also through a link, is refused.

## When to Use

- A person has to edit a text file of your plugin on the disk.
- Not for settings, player data or credentials: those belong in the database of MCLibs.

## Prerequisites

- Java 25. MCLibs 0.11.0 and MCAgents 10.0.0 or newer are server plugins that must be installed beside yours. MCAgents provides the service.
- `plugin.yml` of your plugin has `depend: [MCLibs, MCAgents]`.
- `build.gradle`. GitHub Packages needs a login: the environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`). Your project already compiles against the Spigot, Paper or Folia API.

```groovy
version = '1.0.0'

repositories {
    maven {
        url = 'https://maven.pkg.github.com/MCEngine/mclibs'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    compileOnly 'io.github.mcengine:mclibs-bukkit:0.12.0'
}
```
- Never shade MCLibs into your jar.

## Steps

1. Take the service from the services manager, and call `open` from a class of your own plugin. That class decides which folder you get:

```java
import io.github.mcengine.mclibs.api.disk.DiskAccess;
import io.github.mcengine.mclibs.api.disk.DiskFolder;

DiskFolder folder = getServer().getServicesManager().load(DiskAccess.class).open();
```

2. Use it off the game threads, because every function waits for the disk:

```java
getServer().getScheduler().runTaskAsynchronously(this, () -> {
    folder.write("notes/rules.txt", "Be kind.");
    getLogger().info(folder.read("notes/rules.txt").orElse("no rules"));
    folder.list("notes").forEach(getLogger()::info);
    folder.delete("notes/rules.txt");
});
```

On Folia use its async scheduler instead.

Rules:

- `load` gives null while MCAgents is not running.
- A path is relative, with `/` between its parts. `list` gives the files of one folder and `folders` its folders, both as paths you can use again.
- A path out of the folder throws `SecurityException`. A disk that fails throws `UncheckedIOException`.

## Verification

1. Start the server with the code of step 2. The log shows `Be kind.` and `notes/rules.txt`.
2. `folder.read("../MCLibs/config.yml")` throws a `SecurityException`.
