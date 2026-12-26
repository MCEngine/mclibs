package io.github.mcengine.mclibs.common.disk;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PluginFolderTest {

    @TempDir
    Path plugins;

    private PluginFolder folder;

    @BeforeEach
    void open() {
        this.folder = new PluginFolder(this.plugins.resolve("Own"));
    }

    @Test
    void writesListsReadsAndDeletes() {
        assertEquals(List.of(), this.folder.list(""));
        this.folder.write("tools/b.md", "two");
        this.folder.write("tools/a.md", "one");

        assertEquals(List.of("tools"), this.folder.folders(""));
        assertEquals(List.of("tools/a.md", "tools/b.md"), this.folder.list("tools"));
        assertEquals(Optional.of("one"), this.folder.read("tools/a.md"));

        this.folder.delete("tools/a.md");
        assertEquals(Optional.empty(), this.folder.read("tools/a.md"));
    }

    @Test
    void noPathLeavesTheFolder() throws IOException {
        Files.createDirectories(this.plugins.resolve("Other"));
        Files.writeString(this.plugins.resolve("Other/secret.txt"), "secret");
        // Starts with the same letters as the own folder.
        Files.createDirectories(this.plugins.resolve("Own2"));

        for (String path : List.of("../Other/secret.txt", "a/../../Other/secret.txt", "..\\Other\\secret.txt",
                "../Own2/x.txt", this.plugins.resolve("Other/secret.txt").toString())) {
            assertThrows(SecurityException.class, () -> this.folder.read(path), path);
            assertThrows(SecurityException.class, () -> this.folder.write(path, "x"), path);
            assertThrows(SecurityException.class, () -> this.folder.delete(path), path);
        }
        assertThrows(SecurityException.class, () -> this.folder.list(".."));
        assertThrows(SecurityException.class, () -> this.folder.delete(""));
    }

    @Test
    void noLinkLeavesTheFolder() throws IOException {
        this.folder.write("a.txt", "");
        Files.createDirectories(this.plugins.resolve("Other"));
        Files.createSymbolicLink(this.plugins.resolve("Own/link"), this.plugins.resolve("Other"));
        Files.createSymbolicLink(this.plugins.resolve("Own/new.txt"), this.plugins.resolve("Other/new.txt"));

        assertThrows(SecurityException.class, () -> this.folder.write("link/new.txt", "x"));
        assertThrows(SecurityException.class, () -> this.folder.write("new.txt", "x"));
        assertFalse(Files.exists(this.plugins.resolve("Other/new.txt")));
    }
}
