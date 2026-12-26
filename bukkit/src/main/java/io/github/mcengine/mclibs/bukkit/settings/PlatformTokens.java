package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.common.settings.SettingsStore;
import io.github.mcengine.mclibs.common.settings.StoreKeys;

import java.security.GeneralSecurityException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * The tokens of GitHub, GitLab, Modrinth and other platforms, once for every plugin. A row is a platform, a type and a
 * token. The type is {@value #GLOBAL}, or the project the token is for, such as {@code owner/repository} or the project
 * id of Modrinth.
 *
 * <p>They are encrypted in the database of MCLibs, so servers that share it share them. A person sets them with
 * {@code /mclibs token}. Send a token only to its platform: never log it, show it or hand it to an AI.</p>
 */
public final class PlatformTokens {

    /** The type of the token that counts for every project without a token of its own. */
    public static final String GLOBAL = "global";

    /** Where the rows are among the settings. No plugin has this name. */
    private static final String OWNER = "MCLibs.tokens";
    /** After this time a token that another server changed counts here too. */
    private static final long KEPT_NANOS = 30_000_000_000L;

    private static volatile Rows rows;

    private PlatformTokens() {
    }

    /**
     * What a token is for.
     *
     * @param platform The platform, in lower case.
     * @param type     {@value #GLOBAL} or the project, in lower case.
     */
    record Row(String platform, String type) {
    }

    private record Rows(SettingsHome home, Map<String, String> encrypted, long readAt) {
    }

    /**
     * Finds the token for a project: its own, or else the global one of the platform. It may read the database, so call
     * it off the game threads.
     *
     * @param platform The platform, such as {@code github}, {@code gitlab} or {@code modrinth}; case does not matter.
     * @param project  The project, such as {@code owner/repository}; blank for a request that is about none.
     * @return The token, empty when nobody set one.
     * @throws RuntimeException When the database cannot be reached.
     */
    public static Optional<String> find(String platform, String project) {
        Rows known = rows();
        return (project == null || project.isBlank() ? Optional.<String>empty() : token(known, key(platform, project)))
                .or(() -> token(known, key(platform, GLOBAL)));
    }

    /** {@return what there are tokens for, without the tokens} */
    static List<Row> all() {
        return rows().encrypted().keySet().stream().sorted().map(StoreKeys::name)
                .map(name -> new Row(name.substring(0, name.indexOf('/')), name.substring(name.indexOf('/') + 1))).toList();
    }

    static void save(String platform, String type, String token) {
        String key = key(platform, type);
        SettingsHome home = SettingsHome.current();
        home.store().write(OWNER, key, SettingValues.toJson(home.cipher().encrypt(token, OWNER, key)));
        rows = null;
    }

    static void remove(String platform, String type) {
        SettingsHome.current().store().delete(OWNER, key(platform, type));
        rows = null;
    }

    /**
     * Makes the key of a row, and checks its two parts.
     *
     * @throws IllegalArgumentException When a part has a sign that no platform or project has, or is too long.
     */
    static String key(String platform, String type) {
        String name = platform.trim().toLowerCase(Locale.ROOT);
        String project = type.trim().toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z0-9_-]+")) {
            throw new IllegalArgumentException("A platform is one word, such as github, gitlab or modrinth.");
        }
        String key = StoreKeys.of(name + '/' + project);
        if (!project.matches("[^\\s/]+(/[^\\s/]+)*") || key.length() > SettingsStore.MAX_PATH) {
            throw new IllegalArgumentException("Name '" + GLOBAL + "' or a project, such as owner/repository or a project id.");
        }
        return key;
    }

    private static Optional<String> token(Rows known, String key) {
        String stored = known.encrypted().get(key);
        if (stored == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(known.home().cipher().decrypt(String.valueOf(SettingValues.fromJson(stored)), OWNER, key));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("The token of " + StoreKeys.name(key) + " cannot be read with the settings.key of this"
                    + " server. Set it again with /mclibs token set.", e);
        }
    }

    private static Rows rows() {
        SettingsHome home = SettingsHome.current();
        Rows known = rows;
        if (known == null || known.home() != home || System.nanoTime() - known.readAt() > KEPT_NANOS) {
            known = new Rows(home, home.store().read(OWNER), System.nanoTime());
            rows = known;
        }
        return known;
    }
}
