---
name: mclibs-read-json
description: Lets another plugin read JSON safely, where a missing part reads as empty, and write it, with MCLibs. Use it when your plugin parses or produces JSON text.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Read and Write JSON

Parse and write JSON without null checks.

## When to Use

- Your plugin reads an answer or a file in JSON, or writes one.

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
    compileOnly 'io.github.mcengine:plugin-libs-common:0.5.0'
    compileOnly 'com.google.code.gson:gson:2.15.0'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.common.MCLibsProvider;
import io.github.mcengine.mclibs.common.json.JsonNode;

import java.util.List;
import java.util.Map;

public final class Profiles {

    /** @return the name, empty when the text has none */
    public String nameOf(String text) {
        JsonNode root = MCLibsProvider.parseJson(text);
        return root.get("player").get("name").text();
    }

    public String line(String name, long score) {
        return MCLibsProvider.writeJson(Map.of("name", name, "scores", List.of(score)));
    }

    public String file(String name) {
        return MCLibsProvider.writePrettyJson(Map.of("name", name));
    }
}
```

2. Use these rules and signatures:

- `parseJson(String)` returns `JsonNode`. Blank or invalid text throws `IllegalArgumentException`.
- `writeJson(Object)` writes maps, lists, strings, numbers, booleans and `null` on one line. `writePrettyJson(Object)` indents by two spaces and ends with a newline.
- `JsonNode`: `get(key)`, `at(index)` and missing nodes never throw; `elements()`, `keys()`, `text()`, `asLong(fallback)`, `asBoolean(fallback)`, `raw()`, `isMissing()`, `isObject()`.
- Whole numbers read as `Long`, others as `Double`.
- The server provides Gson at run time. All functions may be called on any thread.

## Verification

1. `nameOf("{}")` returns an empty string.
2. `line("a", 1)` contains `"name":"a"`.
