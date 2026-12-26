package io.github.mcengine.mclibs.common.disk;

import io.github.mcengine.mclibs.common.settings.LocalStore;
import io.github.mcengine.mclibs.common.settings.SqlSettingsStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StoredFolderTest {

    @TempDir
    Path server;

    private StoredFolder folder;

    @BeforeEach
    void open() {
        this.folder = openAgain();
    }

    /** The folder as it is after the server started again. */
    private StoredFolder openAgain() {
        return new StoredFolder(new LocalStore(
                new SqlSettingsStore("org.sqlite.JDBC", "jdbc:sqlite:" + this.server.resolve("local.db"), null, null), "MCTest/files"));
    }

    @Test
    void keepsTextsOverARestart() {
        this.folder.write("notes/rules.md", "Be kind");
        this.folder.write("top.txt", "x");

        StoredFolder again = openAgain();

        assertEquals(Optional.of("Be kind"), again.read("notes/rules.md"));
        assertEquals(List.of("top.txt"), again.list(""));
        assertEquals(List.of("notes"), again.folders(""));
        assertEquals(List.of("notes/rules.md"), again.list("notes/"));
    }

    @Test
    void deletesOneTextOnly() {
        this.folder.write("a.md", "1");
        this.folder.write("a.md.txt", "2");
        this.folder.write("100%.2E.md", "3");
        this.folder.delete("a.md");

        StoredFolder again = openAgain();

        assertEquals(Optional.empty(), again.read("a.md"));
        assertEquals(Optional.of("2"), again.read("a.md.txt"));
        assertEquals(Optional.of("3"), again.read("100%.2E.md"));
        assertEquals(List.of("100%.2E.md", "a.md.txt"), this.folder.list(""));
    }

    @Test
    void refusesAPathThatLeavesTheFolder() {
        assertThrows(SecurityException.class, () -> this.folder.read("../other.md"));
        assertEquals(Optional.empty(), this.folder.read("./missing.md"));
    }
}
