package io.github.mcengine.mclibs.bukkit.version;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Gives a plugin its version check. The version and the repository come from {@code plugin.yml}:
 * Gradle writes {@code version}, and {@code website} is the repository on github.com or gitlab.com.
 */
public final class PluginVersions {

    /** Remembers the first check across {@code /reload}, which loads every class again. */
    private static final String CHECKED_PROPERTY = "mcengine.mclibs.versionChecked.";

    private PluginVersions() {
    }

    /**
     * Checks the version once per server start and adds {@code /{command} version check}. Call it in
     * {@code onEnable}, after the command has its executor and its tab completer.
     *
     * <p>A private repository needs a token, which a person sets with {@code /mclibs token set}, or
     * the environment variable {@code GITHUB_TOKEN} or {@code GITLAB_TOKEN}.</p>
     *
     * @param plugin     The plugin.
     * @param command    The command of {@code plugin.yml} that gets the subcommand.
     * @param permission The node a sender needs for it.
     */
    public static void enable(JavaPlugin plugin, String command, String permission) {
        VersionReporter reporter = VersionReporter.of(plugin);
        PluginCommand target = plugin.getCommand(command);
        if (target != null) {
            VersionCommand subcommand = new VersionCommand(target.getExecutor(), target.getTabCompleter(),
                    permission, reporter::tell);
            target.setExecutor(subcommand);
            target.setTabCompleter(subcommand);
        }
        if (System.getProperty(CHECKED_PROPERTY + plugin.getName()) == null) {
            System.setProperty(CHECKED_PROPERTY + plugin.getName(), "true");
            reporter.log();
        }
    }
}
