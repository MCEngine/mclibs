package io.github.mcengine.mclibs.bukkit.version;

import io.github.mcengine.mclibs.api.git.GitAddress;
import io.github.mcengine.mclibs.api.git.VersionCheck;
import io.github.mcengine.mclibs.bukkit.message.Messages;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcengine.mclibs.bukkit.settings.PlatformTokens;
import io.github.mcengine.mclibs.common.MCLibsGitProvider;
import io.github.mcengine.mclibs.common.MCLibsProvider;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Runs the version check of one plugin and says what it found.
 *
 * @param plugin     The plugin.
 * @param scheduler  Its scheduler.
 * @param repository Where its tags are; empty when {@code plugin.yml} names no repository.
 */
record VersionReporter(Plugin plugin, PlatformScheduler scheduler, Optional<GitAddress> repository) {

    static VersionReporter of(Plugin plugin) {
        return new VersionReporter(plugin, PlatformSchedulers.create(plugin),
                MCLibsGitProvider.address(plugin.getDescription().getWebsite()));
    }

    /** Checks and writes the result to the server log. */
    void log() {
        run((good, text) -> {
            if (good) {
                this.plugin.getLogger().info(text);
            } else {
                this.plugin.getLogger().warning(text);
            }
        });
    }

    /**
     * Checks and tells a command sender the result.
     *
     * @param sender Who asked.
     */
    void tell(CommandSender sender) {
        Messages messages = Messages.of(ChatColor.AQUA, this.plugin.getName());
        messages.info(sender, "Checking for a newer version...");
        run((good, text) -> {
            // The answer may come while the server stops, when nothing can be scheduled any more.
            if (!this.plugin.isEnabled()) {
                return;
            }
            this.scheduler.runForSender(sender, () -> {
                if (good) {
                    messages.success(sender, text);
                } else {
                    messages.error(sender, text);
                }
            });
        });
    }

    /**
     * Runs the check off the game threads.
     *
     * @param result Takes whether the plugin is up to date, and the text to show.
     */
    private void run(BiConsumer<Boolean, String> result) {
        if (this.repository.isEmpty()) {
            result.accept(false, "plugin.yml names no repository on github.com or gitlab.com as website.");
            return;
        }
        GitAddress address = this.repository.get();
        this.scheduler.runAsync(() -> CompletableFuture.supplyAsync(() -> token(address), Runnable::run)
                .thenCompose(token -> MCLibsGitProvider.checkVersion(address, token, this.plugin.getDescription().getVersion()))
                .whenComplete((check, error) -> {
                    if (error == null) {
                        result.accept(check.latest().isPresent() && !check.updateAvailable(), describe(address, check));
                    } else {
                        result.accept(false, "Could not check for a newer version: " + MCLibsProvider.errorText(error));
                    }
                }));
    }

    private static String token(GitAddress address) {
        return PlatformTokens.find(platform(address), address.project())
                .orElseGet(() -> System.getenv(address.platform().tokenVariable()));
    }

    private static String platform(GitAddress address) {
        return address.platform().name().toLowerCase(Locale.ROOT);
    }

    /**
     * Words a finished check.
     *
     * @param address The repository.
     * @param check   What was found.
     * @return The text.
     */
    static String describe(GitAddress address, VersionCheck check) {
        if (check.latest().isEmpty()) {
            return "Found no version tag at " + address.url() + ". A private repository needs a token: use "
                    + "/mclibs token set " + platform(address) + " " + address.project() + ".";
        }
        return check.updateAvailable()
                ? "Version " + check.latest().get() + " is available, " + check.installed() + " is installed: " + address.url()
                : "Version " + check.installed() + " is up to date.";
    }
}
