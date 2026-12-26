package io.github.mcengine.mclibs.bukkit.item;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ItemSlotsTest {

    /** A stack of up to 64 that keeps its amount; a real one needs a server. */
    private static ItemStack stack(String kind, int amount) {
        ItemStack item = mock(ItemStack.class, kind);
        int[] now = {amount};
        Material material = mock(Material.class);
        when(item.getType()).thenReturn(material);
        when(item.getMaxStackSize()).thenReturn(64);
        when(item.getAmount()).thenAnswer(call -> now[0]);
        doAnswer(call -> now[0] = call.getArgument(0)).when(item).setAmount(anyInt());
        when(item.isSimilar(any())).thenAnswer(call -> kind.equals(String.valueOf(call.<Object>getArgument(0))));
        when(item.clone()).thenAnswer(call -> stack(kind, now[0]));
        return item;
    }

    private static int[] amounts(ItemStack[] slots) {
        return Arrays.stream(slots).mapToInt(item -> item == null ? 0 : item.getAmount()).toArray();
    }

    @Test
    void fillsStacksOfTheSameItemBeforeEmptySlots() {
        ItemStack[] slots = {null, stack("dirt", 60), stack("stone", 1)};
        assertNull(ItemSlots.add(slots, stack("dirt", 10)));
        assertArrayEquals(new int[]{6, 64, 1}, amounts(slots));
    }

    @Test
    void returnsWhatDoesNotFitAndLeavesTheItemAlone() {
        ItemStack[] slots = {stack("dirt", 60), stack("stone", 1)};
        ItemStack item = stack("dirt", 10);
        assertEquals(6, ItemSlots.add(slots, item).getAmount());
        assertEquals(10, item.getAmount());
    }
}
