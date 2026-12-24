---
name: mclibs-hash-file
description: Lets another plugin compute the SHA-256 of bytes or of a file in lower-case hex with MCLibs. Use it when your plugin verifies a download or compares files.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Hash Bytes or a File With SHA-256

Check that a file or data is the expected one.

## When to Use

- Your plugin verifies a downloaded file against a published hash.

## Prerequisites

- Java 25. MCLibs is a server plugin that must be installed beside yours.
- `plugin.yml` of your plugin:

```yaml
depend: [MCLibs]
```

- `build.gradle`. GitHub Packages needs a login: the environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`). Your project already compiles against the Spigot, Paper or Folia API. The server provides Gson; it is needed to compile. `plugin-libs-common` brings `plugin-libs-api` with it.

```groovy
repositories {
    mavenCentral()
    maven {
        url = 'https://maven.pkg.github.com/MCEngine/plugin-libs'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    compileOnly 'io.github.mcengine:plugin-libs-common:0.3.0'
    compileOnly 'com.google.code.gson:gson:2.14.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.common.MCLibsProvider;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public final class Checks {

    /** Reads the file: call from an async task. */
    public boolean matches(Path file, String expected) {
        return MCLibsProvider.sha256Hex(file).equalsIgnoreCase(expected);
    }

    public String of(String text) {
        return MCLibsProvider.sha256Hex(text.getBytes(StandardCharsets.UTF_8));
    }
}
```

2. Use these rules and signatures:

- `sha256Hex(byte[] bytes)` and `sha256Hex(Path file)` return 64 lower-case hex characters.
- The file form reads the whole file and throws `java.io.UncheckedIOException` when it cannot. Never call it on a game thread.

## Verification

1. `of("abc")` starts with `ba7816bf`.
