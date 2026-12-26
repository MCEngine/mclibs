---
name: mclibs-check-version
description: Lets another plugin tell the server owner that a newer version of it exists, from the tags of its GitHub or GitLab repository, with one MCLibs call. Use it when your plugin needs an update check or a version check command.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Check for a Newer Version

MCLibs reads the tags of your repository, takes the highest version, removes the `v` of the tag and compares it with the version in `plugin.yml`.

## When to Use

- Your plugin should say in the log that an update exists.
- Your plugin should have a `/yourcommand version check` command.

## Prerequisites

- Java 25. MCLibs 0.5.0 or newer is a server plugin that must be installed beside yours.
- The repository is on github.com or gitlab.com, and its releases have tags such as `v1.2.0` or `1.2.0`.
- `plugin.yml` of your plugin. `website` is the web address of the repository:

```yaml
name: YourPlugin
version: ${version}
main: com.example.yourplugin.YourPlugin
api-version: '1.20'
website: https://github.com/ExampleOrg/your-plugin
depend: [MCLibs]
commands:
  yourplugin:
    description: Main command.
    usage: /yourplugin version check
permissions:
  yourplugin.command.version:
    description: Allows /yourplugin version check.
    default: op
```

- `build.gradle`. It writes the project version into `plugin.yml`, so no Java file names a version. GitHub Packages needs a login: the environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`). Your project already compiles against the Spigot, Paper or Folia API.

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
    compileOnly 'io.github.mcengine:mclibs-bukkit:0.10.0'
}

processResources {
    def values = [version: project.version.toString()]
    inputs.properties(values)
    filesMatching('plugin.yml') { expand(values) }
}
```

- Never shade MCLibs into your jar.

## Steps

1. Call `PluginVersions.enable` in `onEnable`, after your command has its executor and tab completer:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import org.bukkit.plugin.java.JavaPlugin;

public final class YourPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        PluginVersions.enable(this, "yourplugin", "yourplugin.command.version");
    }
}
```

This checks once per server start and writes the result to the log. It also answers `/yourplugin version check` and completes it. Every other input still goes to your own executor.

2. For a private repository, let the server owner give a token. Add this to the settings of your plugin:

```yaml
version_check:
  # An access token that may read the repository. Blank uses the environment
  # variable GITHUB_TOKEN, or GITLAB_TOKEN for a repository on gitlab.com.
  token: ''
```

A public repository needs no token.

3. To use the result yourself, call the check directly. It starts an HTTP client, so call it off the game thread:

```java
MCLibsGitProvider.address("https://gitlab.com/example-group/your-plugin").ifPresent(repository ->
        MCLibsGitProvider.checkVersion(repository, null, getDescription().getVersion())
                .thenAccept(check -> {
                    if (check.updateAvailable()) {
                        getLogger().info("Newest version: " + check.latest().get());
                    }
                }));
```

`MCLibsGitProvider` is in `io.github.mcengine.mclibs.common`. The result is `VersionCheck(String installed, Optional<String> latest, boolean updateAvailable)` in `io.github.mcengine.mclibs.api.git`.

Rules:

- `latest` is empty when no tag names a version, and when the repository is private and the token is missing or cannot read it.
- Tags such as `v2.0.0-beta` and `nightly` are left out.
- The future fails when the host refuses, such as at its rate limit, or cannot be reached. It completes off the game threads: schedule back before you touch Bukkit.
- Never log the token.

## Verification

1. Build with a version below your newest tag and start the server. The log says `Version 1.2.0 is available, 1.0.0 is installed`, followed by the address.
2. Run `/yourplugin version check` as an operator. It says the same in chat.
