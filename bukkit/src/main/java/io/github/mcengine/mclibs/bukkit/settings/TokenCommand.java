package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcengine.mclibs.common.log.LogDraft;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/** Runs {@code /mclibs token}, with which a person sets the {@link PlatformTokens}. It never shows one. */
public final class TokenCommand {

    /** The node it needs. */
    static final String PERMISSION = "mcengine.mclibs.command.token";

    private static final String LIST = "list";
    private static final String SET = "set";
    private static final String REMOVE = "remove";

    private static final List<String> USAGE = List.of("token list", "token set <platform> <global|project>",
            "token remove <platform> <global|project>");

    private TokenCommand() {
    }

    /**
     * Gives a command the subcommands.
     *
     * @param mclibs  MCLibs.
     * @param command The command of {@code plugin.yml}.
     */
    public static void enable(JavaPlugin mclibs, String command) {
        CommandGroup.enable(mclibs, command, "token", PERMISSION, USAGE, TokenCommand::run, TokenCommand::words);
    }

    static CompletableFuture<String> run(CommandSender sender, String[] args) {
        String action = args.length < 2 ? "" : args[1].toLowerCase(Locale.ROOT);
        if (action.equals(LIST) && args.length == 2) {
            return LogContext.async(TokenCommand::listed);
        }
        if (args.length != 4) {
            return null;
        }
        return switch (action) {
            case SET -> set(sender, args[2], args[3]);
            case REMOVE -> LogContext.async(() -> remove(args[2], args[3]));
            default -> null;
        };
    }

    private static String listed() {
        List<PlatformTokens.Row> rows = PlatformTokens.all();
        return rows.isEmpty() ? "There are no tokens. Add one with /mclibs token set <platform> <global|project>."
                : rows.stream().map(row -> row.platform() + " | " + row.type() + " | (hidden)")
                        .collect(Collectors.joining("\n", "platform | type | token\n", ""));
    }

    private static CompletableFuture<String> set(CommandSender sender, String platform, String type) {
        try {
            PlatformTokens.key(platform, type);
        } catch (IllegalArgumentException e) {
            return CompletableFuture.completedFuture(e.getMessage());
        }
        return SecretQuestion.INSTANCE.ask(CommandGroup.caller(sender), "the " + platform + " token for " + type)
                .thenApply(answer -> answer.map(token -> {
                    PlatformTokens.save(platform, type, token);
                    record("token.saved", platform, type);
                    return "Saved. Every plugin uses it now, on other servers with the same database within a minute.";
                }).orElse("Nothing changed: no token was typed."));
    }

    private static String remove(String platform, String type) {
        PlatformTokens.remove(platform, type);
        record("token.removed", platform, type);
        return "There is no " + platform + " token for " + type + " any more.";
    }

    private static void record(String change, String platform, String type) {
        Plugin mclibs = JavaPlugin.getProvidingPlugin(TokenCommand.class);
        PluginLogs.of(mclibs).record(LogDraft.audit(change).source("settings").with("platform", platform).with("for", type));
    }

    private static Collection<String> words(String[] args) {
        return switch (args.length) {
            case 2 -> List.of(LIST, SET, REMOVE);
            case 3 -> LIST.equalsIgnoreCase(args[1]) ? List.of() : List.of("github", "gitlab", "modrinth", "hangar");
            case 4 -> LIST.equalsIgnoreCase(args[1]) ? List.of() : List.of(PlatformTokens.GLOBAL);
            default -> List.of();
        };
    }
}
