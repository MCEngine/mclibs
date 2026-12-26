package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.common.settings.LocalStore;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LocalDataTest {

    @TempDir
    Path folder;

    @Test
    void eachPluginKeepsItsOwnTexts() {
        LocalData.open(this.folder);
        LocalStore shop = of("Shop");
        shop.write("unsaved.one", "a");
        shop.write("unsaved.two", "b");
        of("Bank").write("unsaved.one", "c");
        assertEquals(Map.of("unsaved.one", "a", "unsaved.two", "b"), shop.read());

        shop.delete("unsaved.one");
        assertEquals(Map.of("unsaved.two", "b"), shop.read());
        assertEquals(Map.of("unsaved.one", "c"), of("Bank").read());
        assertThrows(IllegalArgumentException.class, () -> shop.write("", "a"));
    }

    @Test
    void keepsTextFilesApartFromTheOtherTexts() {
        LocalData.open(this.folder);
        Plugin shop = mock(Plugin.class);
        when(shop.getName()).thenReturn("Shop");
        LocalData.files(shop).write("notes/rules.md", "Be kind");

        assertEquals(Map.of(), of("Shop").read());
        assertEquals("notes/rules.md", FilesCommand.listed(LocalData.files(shop)));
        assertEquals("Be kind", FilesCommand.read(LocalData.files(shop), "notes/rules.md"));
        FilesCommand.delete(LocalData.files(shop), "notes/rules.md");
        LocalData.open(this.folder);
        assertEquals("There are no text files.", FilesCommand.listed(LocalData.files(shop)));
    }

    private static LocalStore of(String name) {
        Plugin plugin = mock(Plugin.class);
        when(plugin.getName()).thenReturn(name);
        return LocalData.of(plugin);
    }
}
