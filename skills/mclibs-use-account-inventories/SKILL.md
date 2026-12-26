---
name: mclibs-use-account-inventories
description: Gives a clan, guild, party or any other account a shared inventory and ender chest, finds accounts by unique name, and deletes them with their items. Use it when your plugin has groups of players that should own items together, on MCMultiverse or MCRealm.
metadata:
  tags: agents/skill plugin/mclibs
  updated: "2026-12-26"
---

# Give an Account an Inventory

Let an account of your plugin own an inventory and an ender chest that its members open together. MCMultiverse or MCRealm stores the items.

## When to Use

- Your plugin has clans, guilds or something like them, and they should own items.
- A group is closed, or a player is banned, and their items must go.

## Prerequisites

- Java 25. MCLibs 0.9.0 or newer is a server plugin that must be installed beside yours.
- `plugin.yml` of your plugin:

```yaml
depend: [MCLibs]
```

- `build.gradle`. GitHub Packages needs a login: the environment variables `GITHUB_ACTOR` and `GITHUB_TOKEN` (scope `read:packages`). Your project already compiles against the Spigot, Paper or Folia API. `mclibs-bukkit` brings `mclibs-common` and `mclibs-api` with it.

```groovy
repositories {
    mavenCentral()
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
```

- Never shade MCLibs into your jar.

## Steps

1. Add both plugins to `plugin.yml`. A server runs one of them, and your plugin must work without:

```yaml
softdepend: [MCMultiverse, MCRealm]
```

2. Look the service up each time you need it:

```java
package com.example.yourplugin;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountInventories;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class ClanItems {

    private static Optional<AccountInventories> service() {
        return Optional.ofNullable(Bukkit.getServicesManager().load(AccountInventories.class));
    }

    /** Creates the storage of a clan and gives it its unique name. */
    public CompletableFuture<String> create(UUID clan, String name) {
        return service().map(items -> items.setAccountName(new Account("clan", clan), name))
                .orElseGet(() -> CompletableFuture.failedFuture(new IllegalStateException("No MCMultiverse or MCRealm")));
    }

    /** Shows the first inventory page to a member. Check the membership before. */
    public void open(Player member, UUID clan) {
        service().ifPresent(items -> items.openInventory(member.getUniqueId(), new Account("clan", clan), 1));
    }

    /** Deletes the clan. Its leader gets the items. */
    public CompletableFuture<Boolean> close(UUID clan, UUID leader) {
        return service().map(items -> items.deleteAccount(new Account("clan", clan), leader))
                .orElseGet(() -> CompletableFuture.completedFuture(true));
    }
}
```

3. Follow these rules:

- Items belong to the account type and UUID. The unique name only finds the account: `findAccountByName(type, name)` and `searchAccounts(type, text, limit)`.
- An account type is lower-case snake_case, such as `clan`. A name has `a-z`, `0-9` and single `-`, at most 32 characters. Upper case and spaces are accepted and changed. `setAccountName` fails with `AccountNameTakenException` when another account of the type has it, and with `null` as name it takes the name away.
- `openInventory(viewer, account, page)` and `openEnderChest(viewer, account, page)` check no membership. That is your job. Everyone who has the same page open sees the same live items.
- `setAccountPages(account, new AccountPages(inventory, enderChest))` changes how many pages an account has.
- `deleteAccount(account)` deletes the items too. `deleteAccount(account, heir)` gives them to an online player: inventory pages first, then ender chest pages, and the rest drops where they stand. It returns `false` when items are left, which happens on MCRealm because items belong to a realm. Ask again when the heir is in another realm.
- Both fail and change nothing while a page of the account is open or the player is online.
- No function blocks. A future completes on a storage or server thread, so schedule work on a player yourself.

## Verification

1. Create a clan, open its inventory with two members and put an item in. Both see it.
2. Close the clan with a leader online. The leader has the item, and the name is free again.
