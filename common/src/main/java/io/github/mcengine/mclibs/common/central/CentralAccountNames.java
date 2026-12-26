package io.github.mcengine.mclibs.common.central;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountNameTakenException;
import io.github.mcengine.mclibs.api.account.AccountNames;
import io.github.mcengine.mclibs.api.account.NamedAccount;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** The unique names of accounts on the central server, under the routes of one plugin. */
public final class CentralAccountNames {

    private final CentralHttpClient client;
    private final String prefix;

    /**
     * @param client The client of the central server.
     * @param prefix The start of the plugin's routes, such as {@code /api/mcrealm}.
     */
    public CentralAccountNames(CentralHttpClient client, String prefix) {
        this.client = client;
        this.prefix = prefix;
    }

    /**
     * Finds an account by its name.
     *
     * @param type The account type.
     * @param name The name as a person typed it.
     * @return The account, or empty. Fails with {@link IllegalArgumentException} for a text that is no name.
     */
    public CompletableFuture<Optional<Account>> find(String type, String name) {
        String stored;
        try {
            stored = AccountNames.of(type, name);
        } catch (IllegalArgumentException e) {
            return CompletableFuture.failedFuture(e);
        }
        return this.client.read(this.prefix + "/account-names/" + encode(type) + "/" + encode(stored), Optional.empty(),
                json -> Optional.of(named(json.getAsJsonObject().get("account")).account()));
    }

    /**
     * Searches accounts by a part of their name.
     *
     * @param type  The account type.
     * @param text  The part; empty finds all.
     * @param limit The most results, held between 1 and 100.
     * @return The accounts, by name.
     */
    public CompletableFuture<List<NamedAccount>> search(String type, String text, int limit) {
        String part = AccountNames.searchable(type, text);
        if (part.length() > AccountNames.MAX_LENGTH) {
            return CompletableFuture.completedFuture(List.of());
        }
        return this.client.read(this.prefix + "/account-names?account_type=" + encode(type) + "&name=" + encode(part)
                + "&limit=" + Math.clamp(limit, 1, 100), List.of(), json -> {
                    List<NamedAccount> found = new ArrayList<>();
                    json.getAsJsonObject().getAsJsonArray("accounts").forEach(row -> found.add(named(row)));
                    return found;
                });
    }

    /**
     * Reads an account's name.
     *
     * @param account The account.
     * @return The name, or empty.
     */
    public CompletableFuture<Optional<String>> name(Account account) {
        return this.client.read(path(account), Optional.empty(),
                json -> Optional.of(named(json.getAsJsonObject().get("account")).name()));
    }

    /**
     * Names an account, creating it when it is missing.
     *
     * @param account The account.
     * @param text    The name as a person typed it, or {@code null} to take the name away.
     * @return The stored name, or {@code null}. Fails with {@link AccountNameTakenException} when another account of
     *         the type has it, and with {@link IllegalArgumentException} when it is not valid.
     */
    public CompletableFuture<String> set(Account account, String text) {
        if (text == null) {
            return this.client.write("DELETE", path(account), null).thenApply(done -> null);
        }
        String name;
        try {
            name = AccountNames.of(account.type(), text);
        } catch (IllegalArgumentException e) {
            return CompletableFuture.failedFuture(e);
        }
        JsonObject body = new JsonObject();
        body.addProperty("name", name);
        return this.client.write("PUT", path(account), body).handle((done, error) -> {
            if (error == null) {
                return name;
            }
            Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
            throw new CompletionException(cause instanceof CentralServerException refused && refused.status() == 409
                    ? new AccountNameTakenException(name) : cause);
        });
    }

    private String path(Account account) {
        return this.prefix + "/accounts/" + encode(account.type()) + "/" + account.uuid() + "/name";
    }

    private static NamedAccount named(JsonElement row) {
        JsonObject account = row.getAsJsonObject();
        return new NamedAccount(new Account(account.get("account_type").getAsString(),
                UUID.fromString(account.get("account_uuid").getAsString())), account.get("name").getAsString());
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
