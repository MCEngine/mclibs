---
name: mclibs-compare-versions
description: Lets another plugin order version names such as v1.10, 1.9 and 2.0-beta with MCLibs. Use it when your plugin decides whether a version is newer than the installed one.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Compare Version Names

Order version names the way plugin sites mean them.

## When to Use

- Your plugin compares two version names.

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
    compileOnly 'io.github.mcengine:plugin-libs-common:0.7.0'
    compileOnly 'com.google.code.gson:gson:2.15.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.common.MCLibsProvider;

import java.util.ArrayList;
import java.util.List;

public final class Versions {

    public boolean updateOffered(String offered, String installed) {
        return MCLibsProvider.isNewerVersion(offered, installed);
    }

    public boolean alreadyHas(String offered, String installed) {
        return MCLibsProvider.isSameVersion(offered, installed);
    }

    public List<String> oldestFirst(List<String> versions) {
        List<String> sorted = new ArrayList<>(versions);
        sorted.sort(MCLibsProvider::compareVersions);
        return sorted;
    }
}
```

2. Use these rules and signatures:

- `isNewerVersion(String candidate, String installed)`, `isSameVersion(String a, String b)`, `compareVersions(String a, String b)`.
- A leading `v` is ignored. Parts split on `.`, `-`, `_`, `+` and spaces. Numbers compare as numbers.
- `1.2.0` equals `1.2`. `1.2-beta` is older than `1.2`. `1.10` is newer than `1.9`.
- `null` reads as empty. The functions may be called on any thread.

## Verification

1. `updateOffered("v1.10", "1.9")` is `true`.
2. `alreadyHas("1.2.0", "v1.2")` is `true`.
