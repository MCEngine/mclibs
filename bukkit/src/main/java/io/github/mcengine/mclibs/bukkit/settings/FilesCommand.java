package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.api.disk.DiskFolder;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcengine.mclibs.common.log.LogDraft;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/** Runs {@code /mclibs files}, with which a person reads the text files that plugins keep in the local database. */
public final class FilesCommand {

    /** The node it needs. */
    static final String PERMISSION = "mcengine.mclibs.command.files";

    private static final String LIST = "list";
    private static final String READ = "read";
    private static final String DELETE = "delete";

    private static final List<String> USAGE = List.of("files list <plugin>", "files read <plugin> <file>",
            "files delete <plugin> <file>");

    private FilesCommand() {
    }

    /**
     * Gives a command the subcommands.
     *
     * @param mclibs  MCLibs.
     * @param command The command of {@code plugin.yml}.
     */
    public static void enable(JavaPlugin mclibs, String command) {
        CommandGroup.enable(mclibs, command, "files", PERMISSION, USAGE, FilesCommand::run, FilesCommand::words);
    }

    private static CompletableFuture<String> run(CommandSender sender, String[] args) {
        if (args.length < 3) {
            return null;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        Plugin plugin = Stream.of(Bukkit.getPluginManager().getPlugins())
                .filter(found -> found.getName().equalsIgnoreCase(args[2])).findFirst().orElse(null);
        if (plugin == null) {
            return CompletableFuture.completedFuture("There is no plugin '" + args[2] + "'.");
        }
        // A file name may hold spaces.
        String path = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
        if (path.isEmpty() != action.equals(LIST)) {
            return null;
        }
        return switch (action) {
            case LIST -> LogContext.async(() -> listed(LocalData.files(plugin)));
            case READ -> LogContext.async(() -> read(LocalData.files(plugin), path));
            case DELETE -> LogContext.async(() -> delete(plugin, path));
            default -> null;
        };
    }

    static String listed(DiskFolder files) {
        List<String> all = all(files, "");
        return all.isEmpty() ? "There are no text files." : String.join("\n", all);
    }

    static String read(DiskFolder files, String path) {
        return files.read(path).orElse("There is no file '" + path + "'.");
    }

    static String delete(Plugin plugin, String path) {
        DiskFolder files = LocalData.files(plugin);
        if (files.read(path).isEmpty()) {
            return "There is no file '" + path + "'.";
        }
        files.delete(path);
        PluginLogs.of(plugin).record(LogDraft.audit("file.deleted").source("settings").with("file", path));
        return "'" + path + "' was deleted.";
    }

    private static List<String> all(DiskFolder files, String folder) {
        List<String> found = new ArrayList<>(files.list(folder));
        files.folders(folder).forEach(below -> found.addAll(all(files, below)));
        return found;
    }

    private static Collection<String> words(String[] args) {
        return switch (args.length) {
            case 2 -> List.of(LIST, READ, DELETE);
            case 3 -> Stream.of(Bukkit.getPluginManager().getPlugins()).map(Plugin::getName).toList();
            case 4 -> {
                Plugin plugin = Bukkit.getPluginManager().getPlugin(args[2]);
                yield plugin == null || LIST.equalsIgnoreCase(args[1]) ? List.of() : all(LocalData.files(plugin), "");
            }
            default -> List.of();
        };
    }
}
