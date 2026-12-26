package io.github.mcengine.mclibs.common.account;

import io.github.mcengine.mclibs.api.access.AccessRule;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountInventories;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountLookupTest {

    private static final Account STEVE = Account.player(UUID.randomUUID());

    private final AccountLookup lookup = new AccountLookup((AccountInventories) Proxy.newProxyInstance(
            getClass().getClassLoader(), new Class<?>[]{AccountInventories.class}, (proxy, method, args) ->
                    CompletableFuture.completedFuture(switch (method.getName()) {
                        case "findAccountByName" -> List.of("player", "steve").equals(List.of(args)) ? Optional.of(STEVE) : Optional.empty();
                        case "accountName" -> STEVE.equals(args[0]) ? Optional.of("steve") : Optional.empty();
                        default -> throw new UnsupportedOperationException(method.getName());
                    })));

    @Test
    void findsAnAccountOrSaysWhy() {
        assertEquals(STEVE, this.lookup.player("steve").join());
        for (String type : List.of("clan", "No Type")) {
            Throwable error = assertThrows(CompletionException.class, () -> this.lookup.find(type, "x").join()).getCause();
            assertTrue(assertInstanceOf(IllegalArgumentException.class, error).getMessage().contains(type), error.getMessage());
        }
    }

    @Test
    void describesAccountsByName() {
        Account clan = new Account("clan", UUID.randomUUID());
        assertEquals("player steve", this.lookup.describe(STEVE).join());
        assertEquals("clan " + clan.uuid(), this.lookup.describe(clan).join());
        assertEquals("require premium, deny player steve",
                this.lookup.describe(List.of(AccessRule.require("premium"), AccessRule.deny(STEVE))).join());
    }
}
