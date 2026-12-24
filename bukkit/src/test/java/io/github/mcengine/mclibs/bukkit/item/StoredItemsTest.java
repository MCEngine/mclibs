package io.github.mcengine.mclibs.bukkit.item;

import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StoredItemsTest {

    /** Written the way Bukkit writes an item, which needs a running server. */
    public record Thing(Map<String, Object> values) implements ConfigurationSerializable {

        @Override
        public Map<String, Object> serialize() {
            return this.values;
        }

        public static Thing deserialize(Map<String, Object> values) {
            return new Thing(Map.of("amount", values.get("amount"), "lore", values.get("lore"), "raw", "x"));
        }
    }

    @Test
    void readsWhatItWroteAndKeepsEmptySlots() {
        ConfigurationSerialization.registerClass(Thing.class);
        Thing thing = new Thing(Map.of("amount", 3, "lore", List.of("a", "b"), "raw", "x"));
        Object[] slots = {null, thing, null};
        assertArrayEquals(slots, StoredItems.decodeObjects(StoredItems.encodeObjects(slots), 3));
        assertEquals(0, StoredItems.decode(null, 3).length);
    }

    @Test
    void refusesEveryClassAnItemDoesNotNeed() {
        String crafted = StoredItems.encodeObjects(new Object[]{new File("x")});
        assertThrows(IllegalStateException.class, () -> StoredItems.decodeObjects(crafted, 1));
    }

    @Test
    void refusesMoreSlotsThanExpectedAndTextThatIsNoItems() {
        String two = StoredItems.encodeObjects(new Object[2]);
        assertThrows(IllegalStateException.class, () -> StoredItems.decodeObjects(two, 1));
        assertThrows(IllegalStateException.class, () -> StoredItems.decode("not items", 1));
    }

    @Test
    void compresses() {
        String book = "page ".repeat(100_000);
        assertTrue(StoredItems.encodeObjects(new Object[]{book}).length() < 10_000);
    }
}
