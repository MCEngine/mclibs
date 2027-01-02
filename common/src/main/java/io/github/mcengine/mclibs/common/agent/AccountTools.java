package io.github.mcengine.mclibs.common.agent;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountInventories;
import io.github.mcengine.mclibs.api.account.AccountPages;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcengine.mclibs.api.account.NamedAccount;
import io.github.mcengine.mclibs.api.agent.AgentTool;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The AI tools for accounts with inventories and ender chests. The plugin that
 * stores them registers these under its own name.
 */
public final class AccountTools {

    private static final int MAX_RESULTS = 25;
    private static final int MAX_PAGES = 1000;

    private static final String TYPE = "\"type\":{\"type\":\"string\",\"description\":\"The account type, such as player, clan, guild or party.\"}";
    private static final String NAME = "\"name\":{\"type\":\"string\",\"description\":\"The unique name of the account.\"}";

    private AccountTools() {
    }

    /**
     * Creates the tools.
     *
     * @param inventories What they work on.
     * @param plugin      The start of each tool name.
     * @param permission  The start of each permission node.
     * @return {@code _find_accounts}, {@code _set_account_pages} and {@code _delete_account}.
     */
    public static List<AgentTool> of(AccountInventories inventories, String plugin, String permission) {
        return List.of(
                tool(plugin, permission, "find_accounts", false,
                        "Find accounts that own an inventory and an ender chest by a part of their unique name. "
                                + "Shows the id and the page limits of each.",
                        schema("\"type\"", TYPE, NAME.replace("The unique name of the account.", "A part of the name. Leave it out to list all.")),
                        arguments -> find(inventories, arguments)),
                tool(plugin, permission, "set_account_pages", true,
                        "Change how many inventory and ender chest pages an account may use. Use the add_ arguments when the person wants "
                                + "more or fewer pages than now, and the others for an exact number. A lower limit deletes no page.",
                        schema("\"type\",\"name\"", TYPE, NAME,
                                "\"inventory_pages\":{\"type\":\"integer\",\"description\":\"The exact number of inventory pages, at least 1. Leave it out to keep it.\"}",
                                "\"ender_chest_pages\":{\"type\":\"integer\",\"description\":\"The exact number of ender chest pages, at least 1. Leave it out to keep it.\"}",
                                "\"add_inventory_pages\":{\"type\":\"integer\",\"description\":\"Inventory pages to add to what it has now, negative to take away.\"}",
                                "\"add_ender_chest_pages\":{\"type\":\"integer\",\"description\":\"Ender chest pages to add to what it has now, negative to take away.\"}"),
                        arguments -> withAccount(inventories, arguments, account -> setPages(inventories, account, arguments))),
                tool(plugin, permission, "delete_account", true,
                        "Delete an account with every item in its inventory and ender chest. This cannot be undone. "
                                + "It fails while the account is in use.",
                        schema("\"type\",\"name\"", TYPE, NAME),
                        arguments -> withAccount(inventories, arguments, account ->
                                inventories.deleteAccount(account).thenApply(done -> "Deleted."))));
    }

    private static AgentTool tool(String plugin, String permission, String action, boolean confirmed, String description,
                                  String schema, Function<Map<String, Object>, CompletableFuture<String>> work) {
        String name = plugin + "_" + action;
        return new FunctionTool(name, description, schema, "account", permission + "." + name, confirmed,
                (arguments, caller) -> work.apply(arguments));
    }

    private static String schema(String required, String... properties) {
        return "{\"type\":\"object\",\"properties\":{" + String.join(",", properties) + "},\"required\":[" + required + "]}";
    }

    private static CompletableFuture<String> find(AccountInventories inventories, Map<String, Object> arguments) {
        String type = ToolArguments.text(arguments, "type");
        if (!AccountTypes.isValid(type)) {
            return CompletableFuture.completedFuture("That is no account type.");
        }
        return inventories.searchAccounts(type, ToolArguments.text(arguments, "name"), MAX_RESULTS).thenCompose(found -> {
            List<CompletableFuture<String>> lines = found.stream().map(account -> line(inventories, account)).toList();
            return CompletableFuture.allOf(lines.toArray(CompletableFuture[]::new)).thenApply(done -> lines.isEmpty()
                    ? "No account found." : lines.stream().map(CompletableFuture::join).collect(Collectors.joining("\n")));
        });
    }

    private static CompletableFuture<String> line(AccountInventories inventories, NamedAccount found) {
        return inventories.accountPages(found.account()).thenApply(pages -> found.name() + ", id " + found.account().uuid()
                + pages.map(limits -> ", inventory pages " + limits.inventory() + ", ender chest pages " + limits.enderChest()).orElse(""));
    }

    private static CompletableFuture<String> withAccount(AccountInventories inventories, Map<String, Object> arguments,
                                                         Function<Account, CompletableFuture<String>> work) {
        String type = ToolArguments.text(arguments, "type");
        if (!AccountTypes.isValid(type)) {
            return CompletableFuture.completedFuture("That is no account type.");
        }
        return inventories.findAccountByName(type, ToolArguments.text(arguments, "name")).thenCompose(found ->
                found.map(work).orElseGet(() -> CompletableFuture.completedFuture("No account has that name.")));
    }

    private static CompletableFuture<String> setPages(AccountInventories inventories, Account account, Map<String, Object> arguments) {
        return inventories.accountPages(account).thenCompose(now -> {
            AccountPages pages = now.orElse(new AccountPages(1, 1));
            return inventories.setAccountPages(account, new AccountPages(
                    pages(arguments, "inventory_pages", pages.inventory()),
                    pages(arguments, "ender_chest_pages", pages.enderChest()))).thenApply(stored ->
                    "Done. Inventory pages: " + pages.inventory() + " before, " + stored.inventory() + " now. Ender chest pages: "
                            + pages.enderChest() + " before, " + stored.enderChest() + " now.");
        });
    }

    /** The exact number when it is given, and what has to be added to it. */
    private static int pages(Map<String, Object> arguments, String name, int now) {
        int exact = ToolArguments.integer(arguments, name, now, 1, MAX_PAGES);
        return Math.clamp(exact + ToolArguments.integer(arguments, "add_" + name, 0, -MAX_PAGES, MAX_PAGES), 1, MAX_PAGES);
    }
}
