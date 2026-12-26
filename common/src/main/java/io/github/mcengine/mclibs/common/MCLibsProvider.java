package io.github.mcengine.mclibs.common;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountInventories;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.common.account.AccountLookup;
import io.github.mcengine.mclibs.common.agent.AccountTools;
import io.github.mcengine.mclibs.common.agent.ToolArguments;
import io.github.mcengine.mclibs.common.central.CentralAccountNames;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.central.auth.CentralCredential;
import io.github.mcengine.mclibs.common.central.auth.CentralCredentials;
import io.github.mcengine.mclibs.common.central.auth.Sha256;
import io.github.mcengine.mclibs.common.central.config.CentralUrlPolicy;
import io.github.mcengine.mclibs.common.central.config.ConfigOrEnv;
import io.github.mcengine.mclibs.common.discord.DiscordApi;
import io.github.mcengine.mclibs.common.discord.DiscordConfig;
import io.github.mcengine.mclibs.common.discord.DiscordCredential;
import io.github.mcengine.mclibs.common.http.HttpTransport;
import io.github.mcengine.mclibs.common.http.JdkHttpTransport;
import io.github.mcengine.mclibs.common.http.RestClient;
import io.github.mcengine.mclibs.common.json.Json;
import io.github.mcengine.mclibs.common.json.JsonNode;
import io.github.mcengine.mclibs.common.sql.AccountNameTable;
import io.github.mcengine.mclibs.common.sql.JdbcUrls;
import io.github.mcengine.mclibs.common.sql.SharedAccounts;
import io.github.mcengine.mclibs.common.text.ErrorText;
import io.github.mcengine.mclibs.common.text.SkinTexture;
import io.github.mcengine.mclibs.common.version.VersionComparator;

import java.net.URL;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * The API of MCLibs: one entry to the services of {@code common}. MCLibs holds no state, so every
 * function is static and nothing is registered with Bukkit. GitHub and GitLab are in
 * {@link MCLibsGitProvider}. Records, enums and the Bukkit helpers are
 * used directly.
 */
public final class MCLibsProvider {

    private MCLibsProvider() {
    }

    /**
     * Creates the non-blocking HTTP client that follows redirects. The caller closes it.
     * Returns at once; may be called on a game thread.
     *
     * @param timeout the connect and request timeout
     * @return the transport; the futures of its calls fail when a request cannot be sent
     */
    public static JdkHttpTransport httpTransport(Duration timeout) {
        return new JdkHttpTransport(timeout);
    }

    /**
     * Creates the non-blocking HTTP client with its own timeouts. The caller closes it.
     * Returns at once; may be called on a game thread.
     *
     * @param connectTimeout  how long to wait for a connection
     * @param requestTimeout  how long to wait for an answer
     * @param followRedirects whether a redirect of a {@code GET} is followed
     * @return the transport; the futures of its calls fail when a request cannot be sent
     */
    public static JdkHttpTransport httpTransport(Duration connectTimeout, Duration requestTimeout, boolean followRedirects) {
        return new JdkHttpTransport(connectTimeout, requestTimeout, followRedirects);
    }

    /**
     * Creates a reader of one REST API. Its headers go only to addresses under the base URL.
     * Returns at once; may be called on a game thread.
     *
     * @param transport  sends the requests
     * @param baseUrl    the address of the API
     * @param userAgent  the {@code User-Agent} header
     * @param apiHeaders gives the API's own headers, such as its token, at every request
     * @return the client; its futures fail on a non-2xx answer or unreadable JSON
     */
    public static RestClient restClient(HttpTransport transport, String baseUrl, String userAgent,
            Supplier<Map<String, String>> apiHeaders) {
        return new RestClient(transport, baseUrl, userAgent, apiHeaders);
    }

    /**
     * Creates a Discord sender with the default settings. The caller closes it.
     * Returns at once; may be called on a game thread.
     *
     * @param credential the webhook, or the bot and its channel
     * @param logger     where messages that were not delivered are reported
     * @return the sender; the futures of {@code send} always complete with a result and never fail
     */
    public static DiscordApi discord(DiscordCredential credential, Logger logger) {
        return DiscordApi.create(credential, logger);
    }

    /**
     * Creates a Discord sender. The caller closes it.
     * Returns at once; may be called on a game thread.
     *
     * @param credential the webhook, or the bot and its channel
     * @param config     timeouts, queue size and retry limits
     * @param logger     where messages that were not delivered are reported
     * @return the sender; the futures of {@code send} always complete with a result and never fail
     */
    public static DiscordApi discord(DiscordCredential credential, DiscordConfig config, Logger logger) {
        return DiscordApi.create(credential, config, logger);
    }

    /**
     * Creates a JSON client of the MCEngine central server. The caller closes it.
     * Returns at once; may be called on a game thread.
     *
     * @param baseUrl the server's address; {@code https}, or {@code http} to this machine
     * @param token   the API key: an issued {@code mcc_} key signs each request, any other key is a bearer token
     * @param timeout how long each request may take, with its answer
     * @return the client; the futures of its calls fail when a call did not succeed
     * @throws IllegalArgumentException when the address must not be used
     */
    public static CentralHttpClient centralClient(String baseUrl, String token, Duration timeout) {
        return new CentralHttpClient(baseUrl, token, timeout);
    }

    /**
     * Chooses how a request to the central server is authenticated.
     * Returns at once; may be called on a game thread. An issued key needs BouncyCastle,
     * which the server loads for MCLibs.
     *
     * @param apiKey an issued {@code mcc_} key, or the master key
     * @return a signer for an issued key, otherwise a bearer credential
     */
    public static CentralCredential centralCredential(String apiKey) {
        return CentralCredentials.from(apiKey);
    }

    /**
     * Builds the address of a MySQL server for Connector/J. The connection is encrypted when the server can.
     * Returns at once; may be called on a game thread.
     *
     * @param host      the host
     * @param port      the port
     * @param database  the database name
     * @param verifyTls whether to refuse a server without a valid certificate for the host
     * @return the JDBC address
     */
    public static String mysqlUrl(String host, int port, String database, boolean verifyTls) {
        return JdbcUrls.mysql(host, port, database, verifyTls);
    }

    /**
     * Builds the address of a PostgreSQL server. The connection is encrypted when the server can.
     * Returns at once; may be called on a game thread.
     *
     * @param host      the host
     * @param port      the port
     * @param database  the database name
     * @param verifyTls whether to refuse a server without a valid certificate for the host
     * @return the JDBC address
     */
    public static String postgresqlUrl(String host, int port, String database, boolean verifyTls) {
        return JdbcUrls.postgresql(host, port, database, verifyTls);
    }

    /**
     * Picks a setting from the configuration, or from the environment when the configuration is blank.
     * Returns at once; may be called on a game thread.
     *
     * @param configValue the value in the settings, may be {@code null}
     * @param envName     the environment variable to read otherwise
     * @param env         reads a variable, such as {@code System::getenv}
     * @return the trimmed value, empty when neither place sets it
     */
    public static String centralSetting(String configValue, String envName, Function<String, String> env) {
        return ConfigOrEnv.pick(configValue, envName, env);
    }

    /**
     * Tells why a central server address must not be used. Only {@code https} is allowed, except
     * plain {@code http} to this machine.
     * Returns at once; may be called on a game thread.
     *
     * @param url the address
     * @return the reason, or empty when the address may be used
     */
    public static Optional<String> centralUrlProblem(String url) {
        return CentralUrlPolicy.problem(url);
    }

    /**
     * Creates the shared {@code accounts} table when it does not exist.
     * Blocks; never call it on a game thread.
     *
     * @param dialect    the database of the connection
     * @param connection the connection
     * @throws SQLException when the statement fails
     */
    public static void createAccountsTable(SharedAccounts dialect, Connection connection) throws SQLException {
        dialect.createTable(connection);
    }

    /**
     * Adds an account to the shared table when it is not there, so rows can reference it.
     * Blocks; never call it on a game thread.
     *
     * @param dialect    the database of the connection
     * @param connection the connection; its transaction is kept
     * @param account    the account
     * @throws SQLException when the statement fails
     */
    public static void ensureAccount(SharedAccounts dialect, Connection connection, Account account) throws SQLException {
        dialect.ensure(connection, account);
    }

    /**
     * Binds an account's UUID to a statement the way the database stores it.
     * Does no I/O; call it where the statement is used, which is never a game thread.
     *
     * @param dialect   the database of the statement
     * @param statement the statement
     * @param index     the parameter index
     * @param account   the account
     * @throws SQLException when the value cannot be bound
     */
    public static void bindAccountUuid(SharedAccounts dialect, PreparedStatement statement, int index, Account account)
            throws SQLException {
        dialect.bindUuid(statement, index, account);
    }

    /**
     * Gets the shared {@code account_names} table, which finds accounts by their unique name.
     * Returns at once; the functions of the table block, so never call them on a game thread.
     *
     * @param dialect the database of the connections
     * @return the table
     */
    public static AccountNameTable accountNames(SharedAccounts dialect) {
        return new AccountNameTable(dialect);
    }

    /**
     * Gets the unique account names a plugin keeps on the central server.
     * Returns at once; no function of the result blocks.
     *
     * @param client the client of the central server
     * @param prefix the start of the plugin's routes, such as {@code /api/mcrealm}
     * @return the names
     */
    public static CentralAccountNames centralAccountNames(CentralHttpClient client, String prefix) {
        return new CentralAccountNames(client, prefix);
    }

    /**
     * Gets what turns the names people type into accounts, for commands and AI tools.
     * Returns at once; no function of the result blocks.
     *
     * @param inventories knows the names
     * @return the lookup
     */
    public static AccountLookup accountLookup(AccountInventories inventories) {
        return new AccountLookup(inventories);
    }

    /**
     * Creates the AI tools that find, change and delete accounts with their inventories and ender chests.
     * Returns at once; may be called on a game thread.
     *
     * @param inventories what the tools work on
     * @param plugin      the start of each tool name, such as {@code mcrealm}
     * @param permission  the start of each permission node, such as {@code mcrealm.tool}
     * @return the tools
     */
    public static List<AgentTool> accountTools(AccountInventories inventories, String plugin, String permission) {
        return AccountTools.of(inventories, plugin, permission);
    }

    /**
     * Reads a JSON text.
     * Returns at once; may be called on a game thread.
     *
     * @param text the JSON
     * @return the value; a member that is missing reads as empty
     * @throws IllegalArgumentException when the text is blank or not JSON
     */
    public static JsonNode parseJson(String text) {
        return Json.parse(text);
    }

    /**
     * Writes maps, collections, strings, numbers, booleans and {@code null} as one line of JSON.
     * Returns at once; may be called on a game thread.
     *
     * @param value the value
     * @return the JSON
     */
    public static String writeJson(Object value) {
        return Json.write(value);
    }

    /**
     * Writes a value as indented JSON, for files people read.
     * Returns at once; may be called on a game thread.
     *
     * @param value the value
     * @return the JSON, indented by two spaces
     */
    public static String writePrettyJson(Object value) {
        return Json.writePretty(value);
    }

    /**
     * Orders two version names such as {@code v1.10} and {@code 1.9}.
     * Returns at once; may be called on a game thread.
     *
     * @param a one version
     * @param b the other
     * @return below zero when {@code a} is older, zero when equal, above zero when newer
     */
    public static int compareVersions(String a, String b) {
        return VersionComparator.INSTANCE.compare(a, b);
    }

    /**
     * Tells whether a version is newer than the installed one.
     * Returns at once; may be called on a game thread.
     *
     * @param candidate the version offered
     * @param installed the version installed
     * @return true when the candidate is newer
     */
    public static boolean isNewerVersion(String candidate, String installed) {
        return VersionComparator.isNewer(candidate, installed);
    }

    /**
     * Tells whether two names are the same version, such as {@code v1.2.0} and {@code 1.2}.
     * Returns at once; may be called on a game thread.
     *
     * @param a one version
     * @param b the other
     * @return true when they are equal
     */
    public static boolean isSameVersion(String a, String b) {
        return VersionComparator.same(a, b);
    }

    /**
     * Turns an error, often the wrapper a future failed with, into one line about its root cause.
     * Returns at once; may be called on a game thread.
     *
     * @param error the error
     * @return the root cause's message, or its class name when it has none
     */
    public static String errorText(Throwable error) {
        return ErrorText.of(error);
    }

    /**
     * Hashes bytes with SHA-256.
     * Returns at once; may be called on a game thread.
     *
     * @param bytes the bytes
     * @return the hash in lower-case hex
     */
    public static String sha256Hex(byte[] bytes) {
        return Sha256.hex(bytes);
    }

    /**
     * Hashes a file with SHA-256.
     * Reads the file; never call it on a game thread.
     *
     * @param file the file
     * @return the hash in lower-case hex
     * @throws java.io.UncheckedIOException when the file cannot be read
     */
    public static String sha256Hex(Path file) {
        return Sha256.hex(file);
    }

    /**
     * Reads the skin address out of the texture value of a player head.
     * Returns at once; may be called on a game thread.
     *
     * @param base64 the texture value, may be {@code null}
     * @return the address, empty when the value is not a texture
     */
    public static Optional<URL> skinUrl(String base64) {
        return SkinTexture.skinUrl(base64);
    }

    /**
     * Writes a skin address as the texture value of a player head.
     * Returns at once; may be called on a game thread.
     *
     * @param skin the skin address
     * @return the texture value in Base64
     */
    public static String skinTexture(URL skin) {
        return SkinTexture.encode(skin);
    }

    /**
     * Reads a text argument that an AI passed to a tool.
     * Returns at once; may be called on a game thread.
     *
     * @param arguments the arguments
     * @param name      the argument name
     * @return the trimmed text, empty when it is missing
     */
    public static String textArgument(Map<String, Object> arguments, String name) {
        return ToolArguments.text(arguments, name);
    }

    /**
     * Reads a whole number that an AI passed to a tool.
     * Returns at once; may be called on a game thread.
     *
     * @param arguments the arguments
     * @param name      the argument name
     * @param fallback  the value when it is missing or not a number
     * @param min       the lowest value returned
     * @param max       the highest value returned
     * @return the number, held between {@code min} and {@code max}
     */
    public static int integerArgument(Map<String, Object> arguments, String name, int fallback, int min, int max) {
        return ToolArguments.integer(arguments, name, fallback, min, max);
    }
}
