package io.github.mcengine.mclibs.bukkit.agent;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.api.disk.DiskFolder;
import io.github.mcengine.mclibs.common.agent.FunctionTool;
import io.github.mcengine.mclibs.common.agent.ToolArguments;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.log.PluginLog;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * The AI tools for the text files of one plugin, which are in the local database and not on the disk. A caller without the node is never
 * offered them, so they cost that caller no tokens.
 *
 * <p>Only plain text is reached. A database, a key and anything a server can run stay out of the
 * reach of the AI, whoever asks.</p>
 */
final class FileTools {

    private static final Set<String> TEXT = Set.of("txt", "md", "json", "yml", "yaml", "csv");
    private static final String DEFAULT_KIND = ".md";
    private static final int MAX_CHARACTERS = 20_000;
    private static final String NOTHING = "There are no text files here.";
    private static final String PATH = "\"path\":{\"type\":\"string\",\"description\":\"%s\"}";

    private final DiskFolder folder;
    private final PluginLog log;

    private FileTools(DiskFolder folder, PluginLog log) {
        this.folder = folder;
        this.log = log;
    }

    /**
     * Creates the tools.
     *
     * @param plugin     The plugin name.
     * @param folder     Its text files.
     * @param permission The node both of them need.
     * @param log        The log of the plugin, which gets the path of every file written or deleted.
     * @return The tools that read and change files.
     */
    static List<AgentTool> of(String plugin, DiskFolder folder, String permission, PluginLog log) {
        FileTools tools = new FileTools(folder, log);
        String prefix = plugin.toLowerCase(Locale.ROOT);
        String kinds = String.join(", ", TEXT.stream().sorted().toList());
        return List.of(
                new FunctionTool(prefix + "_read_file",
                        "Reads a text file (" + kinds + ") of " + plugin + ", or lists them. They are in the database, not on the disk.",
                        "{\"type\":\"object\",\"properties\":{" + PATH.formatted("The file or folder. Leave it out for everything.") + "}}",
                        "files", permission, false,
                        (arguments, caller) -> CompletableFuture.supplyAsync(() -> tools.read(ToolArguments.text(arguments, "path")))),
                new FunctionTool(prefix + "_change_file",
                        "Writes a text file (" + kinds + ") of " + plugin + " in place of the old one, or deletes it."
                                + " Read the file first. It is saved in the database, not on the disk. Settings are not in files. A path without an ending gets " + DEFAULT_KIND + "."
                                + " Keep one subject in each file, such as one plugin or one player, and name the file after it.",
                        "{\"type\":\"object\",\"properties\":{" + PATH.formatted("The file, such as notes/rules.txt.")
                                + ",\"text\":{\"type\":\"string\",\"description\":\"The whole new text. Leave it out to delete the file.\"}},\"required\":[\"path\"]}",
                        "files", permission, true,
                        (arguments, caller) -> CompletableFuture.supplyAsync(() -> tools.change(arguments, caller))));
    }

    private String read(String path) {
        if (hasEnding(path) && isText(path)) {
            return this.folder.read(path).map(FileTools::shortened).orElse("Error: There is no file '" + path + "'.");
        }
        List<String> files = this.folder.list(path).stream().filter(FileTools::isText).toList();
        List<String> folders = this.folder.folders(path);
        if (files.isEmpty() && folders.isEmpty()) {
            return path.isEmpty() || hasEnding(path) ? NOTHING : this.folder.read(withEnding(path)).map(FileTools::shortened).orElse(NOTHING);
        }
        return "Folders: " + String.join(", ", folders) + "\nFiles: " + String.join(", ", files);
    }

    private String change(Map<String, Object> arguments, ToolCaller caller) {
        String path = withEnding(ToolArguments.text(arguments, "path"));
        if (!isText(path)) {
            return "Error: Only text files can be changed: " + String.join(", ", TEXT.stream().sorted().toList()) + ".";
        }
        if (arguments.get("text") instanceof String text) {
            this.folder.write(path, text);
            record("file.written", path, caller);
            return "'" + path + "' was written.";
        }
        this.folder.delete(path);
        record("file.deleted", path, caller);
        return "'" + path + "' was deleted.";
    }

    /** The path only, never the text. */
    private void record(String type, String path, ToolCaller caller) {
        LogDraft entry = LogDraft.audit(type).source("ai").with("file", path);
        caller.playerUuid().ifPresent(entry::player);
        this.log.record(entry);
    }

    /** {@return the path, as Markdown when it names no kind of file} */
    private static String withEnding(String path) {
        return path.isEmpty() || path.endsWith("/") || hasEnding(path) ? path : path + DEFAULT_KIND;
    }

    private static boolean hasEnding(String path) {
        return path.indexOf('.', path.lastIndexOf('/') + 1) >= 0;
    }

    private static boolean isText(String path) {
        return TEXT.contains(path.substring(path.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT));
    }

    private static String shortened(String text) {
        return text.length() <= MAX_CHARACTERS ? text
                : text.substring(0, MAX_CHARACTERS) + "\n(The file is longer. Do not write it back: the rest would be lost.)";
    }
}
