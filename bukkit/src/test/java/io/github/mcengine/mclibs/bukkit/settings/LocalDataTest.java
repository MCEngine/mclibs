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

    private static LocalStore of(String name) {
        Plugin plugin = mock(Plugin.class);
        when(plugin.getName()).thenReturn(name);
        return LocalData.of(plugin);
    }
}
