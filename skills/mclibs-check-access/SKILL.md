---
name: mclibs-check-access
description: Lets another plugin build access rules for a world or realm and read the answer whether an account may enter, with the types of MCLibs. Use it when your plugin exchanges access rules or decisions with other plugins or the central server.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-24"
---

# Describe and Read Access to a Place

Use the shared types for rules, memberships and decisions.

## When to Use

- Your plugin builds rules for a place, or reads why an account may not enter.
- MCLibs holds these types only. It does not decide: the plugin or server that owns the place decides.

## Prerequisites

- Java 25. MCLibs is a server plugin that must be installed beside yours.
- `plugin.yml` of your plugin:

```yaml
depend: [MCLibs]
```

- `build.gradle`. GitHub Packages needs a login: the environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`). Your project already compiles against the Spigot, Paper or Folia API.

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
    compileOnly 'io.github.mcengine:plugin-libs-api:0.5.1'
}
```

- Never shade MCLibs into your jar.

## Steps

1. Add this class:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.api.access.AccessDecision;
import io.github.mcengine.mclibs.api.access.AccessOutcome;
import io.github.mcengine.mclibs.api.access.AccessRule;
import io.github.mcengine.mclibs.api.access.Membership;
import io.github.mcengine.mclibs.api.account.Account;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class Gate {

    public List<AccessRule> premiumOnly(UUID bannedPlayer) {
        return List.of(AccessRule.require("premium"), AccessRule.deny(Account.player(bannedPlayer)));
    }

    public Membership premiumFor(UUID playerId, Instant until) {
        return new Membership(Account.player(playerId), "premium", until);
    }

    /** @param code the reason code an owner of a place answered with */
    public String explain(String code, List<String> required) {
        AccessOutcome outcome = AccessOutcome.fromCode(code);
        if (outcome == null) {
            return "Unknown answer.";
        }
        AccessDecision decision = new AccessDecision(outcome, required);
        return decision.allowed() ? "Come in." : "Closed to you: " + decision.outcome().code();
    }
}
```

2. Use these rules and signatures:

All types are in `io.github.mcengine.mclibs.api.access`.

- `AccessRule(AccessRuleKind kind, String membershipType, Account account)`: build with `AccessRule.require(type)`, `allow(account)` or `deny(account)`. `names(Account)` tells whether an allow or deny rule is about that account. A rule with the wrong fields throws `IllegalArgumentException`.
- `AccessRuleKind`: `REQUIRE`, `ALLOW`, `DENY`, with `code()` and `fromCode(String)` (`null` when unknown).
- `Membership(Account account, String membershipType, Instant expiresAt)`: `expiresAt` null means never. `isActive(Instant now)`.
- `MembershipTypes.isValid(String)`: lower-case snake_case, starts with a letter, at most 50 characters.
- `AccessDecision(AccessOutcome outcome, List<String> requiredMemberships)`: `allowed()`.
- `AccessOutcome` and its `code()`: allowed are `OPEN` (`open`), `ALLOWED` (`allowed`), `MEMBERSHIP` (`membership`); refused are `CLOSED` (`closed`), `DENIED` (`denied`), `MEMBERSHIP_REQUIRED` (`membership_required`). `fromCode` returns `null` when unknown.
- `Account` is `io.github.mcengine.mclibs.api.account.Account`; `Account.player(UUID)`.
- The records do no I/O and may be used on any thread.

## Verification

1. `explain("closed", List.of())` returns `Closed to you: closed`.
2. `AccessRule.require("Premium")` throws `IllegalArgumentException`.
