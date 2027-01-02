package io.github.mcengine.mclibs.common.agent;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountInventories;
import io.github.mcengine.mclibs.api.account.AccountPages;
import io.github.mcengine.mclibs.api.account.NamedAccount;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.MCLibsProvider;
import io.github.mcengine.mclibs.common.json.Json;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountToolsTest {

    private final Account party = new Account("party", new UUID(0, 7));
    private AccountPages pages = new AccountPages(1, 2);
    private boolean inUse = true;

    private final AccountInventories inventories = (AccountInventories) Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[]{AccountInventories.class}, (proxy, method, arguments) -> switch (method.getName()) {
                case "searchAccounts" -> CompletableFuture.completedFuture(List.of(new NamedAccount(this.party, "the-boys")));
                case "findAccountByName" -> CompletableFuture.completedFuture(
                        arguments[1].equals("the-boys") ? Optional.of(this.party) : Optional.empty());
                case "accountPages" -> CompletableFuture.completedFuture(Optional.of(this.pages));
                case "setAccountPages" -> CompletableFuture.completedFuture(this.pages = (AccountPages) arguments[1]);
                case "deleteAccount" -> this.inUse ? CompletableFuture.failedFuture(new IllegalStateException("in use"))
                        : CompletableFuture.completedFuture(null);
                default -> throw new UnsupportedOperationException(method.getName());
            });

    private String run(int tool, Map<String, Object> arguments) {
        return tools().get(tool).execute(arguments, ToolCaller.SERVER).join();
    }

    private List<AgentTool> tools() {
        return MCLibsProvider.accountTools(this.inventories, "mcrealm", "mcrealm.tool");
    }

    @Test
    void eachToolHasItsNodeAndAValidSchema() {
        for (AgentTool tool : tools()) {
            assertEquals("mcrealm.tool." + tool.getName(), tool.getPermission());
            Json.parse(tool.getParametersJsonSchema());
        }
        assertEquals(List.of(false, true, true), tools().stream().map(AgentTool::needsConfirmation).toList());
    }

    @Test
    void theToolsWorkOnTheNamedAccount() {
        assertEquals("the-boys, id " + this.party.uuid() + ", inventory pages 1, ender chest pages 2", run(0, Map.of("type", "party")));
        assertEquals("No account has that name.", run(1, Map.of("type", "party", "name", "x")));
        run(1, Map.of("type", "party", "name", "the-boys", "inventory_pages", "3"));
        assertEquals(new AccountPages(3, 2), this.pages);
        assertEquals("Done. Inventory pages: 3 before, 5 now. Ender chest pages: 2 before, 1 now.",
                run(1, Map.of("type", "party", "name", "the-boys", "add_inventory_pages", 2, "add_ender_chest_pages", -7)));
        assertTrue(run(2, Map.of("type", "party", "name", "the-boys")).contains("in use"));
        this.inUse = false;
        assertEquals("Deleted.", run(2, Map.of("type", "party", "name", "the-boys")));
        assertEquals("That is no account type.", run(2, Map.of("name", "the-boys")));
    }
}
