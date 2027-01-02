package io.github.mcengine.mclibs.bukkit.agent;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.disk.PluginFolder;
import io.github.mcengine.mclibs.common.log.PluginLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileToolsTest {

    @TempDir
    Path plugins;

    private final List<String> logged = new ArrayList<>();
    private PluginFolder folder;
    private AgentTool read;
    private AgentTool change;

    @BeforeEach
    void create() {
        this.folder = new PluginFolder(this.plugins.resolve("MCTest"));
        List<AgentTool> tools = FileTools.of("MCTest", this.folder, "a.command.files",
                PluginLog.to(entry -> this.logged.add(entry.type() + " " + entry.attributes())));
        this.read = tools.getFirst();
        this.change = tools.getLast();
    }

    @Test
    void writesReadsListsAndDeletesText() {
        assertEquals("'notes/rules.txt' was written.", run(this.change, Map.of("path", "notes/rules.txt", "text", "Be kind")));
        assertEquals("Be kind", run(this.read, Map.of("path", "notes/rules.txt")));
        assertTrue(run(this.read, Map.of()).contains("Folders: notes"));
        assertTrue(run(this.read, Map.of("path", "notes")).contains("notes/rules.txt"));
        assertEquals("'notes/rules.txt' was deleted.", run(this.change, Map.of("path", "notes/rules.txt")));
        assertEquals(Optional.empty(), this.folder.read("notes/rules.txt"));
        assertEquals(List.of("file.written {file=notes/rules.txt}", "file.deleted {file=notes/rules.txt}"), this.logged);
    }

    @Test
    void neverReachesKeysDatabasesAndPrograms() {
        for (String path : List.of("settings.key", "data.db", "tools/run.sh", "tools/run.py", "evil.jar", "run.bat", ".env")) {
            this.folder.write(path, "hidden");
            assertTrue(run(this.change, Map.of("path", path, "text", "x")).startsWith("Error"), path);
            assertFalse(run(this.read, Map.of("path", path)).contains("hidden"), path);
            assertEquals(Optional.of("hidden"), this.folder.read(path));
        }
        assertFalse(run(this.read, Map.of()).contains("settings.key"));
    }

    @Test
    void writesMarkdownWhenNoKindIsNamed() {
        assertEquals("'installed/MCEconomy.md' was written.",
                run(this.change, Map.of("path", "installed/MCEconomy", "text", "3.6.0")));
        assertEquals("3.6.0", run(this.read, Map.of("path", "installed/MCEconomy")));
        assertTrue(run(this.read, Map.of("path", "installed")).contains("installed/MCEconomy.md"));
        assertEquals("'installed/MCEconomy.md' was deleted.", run(this.change, Map.of("path", "installed/MCEconomy")));
        assertTrue(run(this.change, Map.of("path", "", "text", "x")).startsWith("Error"));
        assertTrue(run(this.change, Map.of("path", "notes/", "text", "x")).startsWith("Error"));
    }

    @Test
    void needsTheNodeAndAConfirmationToChange() {
        assertEquals("a.command.files", this.read.getPermission());
        assertEquals("a.command.files", this.change.getPermission());
        assertTrue(this.change.needsConfirmation());
    }

    private static String run(AgentTool tool, Map<String, Object> arguments) {
        return tool.execute(arguments, ToolCaller.SERVER).join();
    }
}
