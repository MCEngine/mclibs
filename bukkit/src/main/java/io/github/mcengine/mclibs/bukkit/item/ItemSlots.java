package io.github.mcengine.mclibs.bukkit.item;

import org.bukkit.inventory.ItemStack;

/** Puts items into an array of slots, such as a stored page, as {@code Inventory#addItem} does for an open one. */
public final class ItemSlots {

    private ItemSlots() {
    }

    /**
     * Adds an item: first to stacks of the same item, then to empty slots.
     *
     * @param slots The slots, {@code null} or air for an empty one. They are changed.
     * @param item  The item. It is not changed.
     * @return What did not fit, or {@code null} when all of it did.
     */
    public static ItemStack add(ItemStack[] slots, ItemStack item) {
        int most = Math.max(1, item.getMaxStackSize());
        int left = item.getAmount();
        for (int slot = 0; slot < slots.length && left > 0; slot++) {
            ItemStack present = slots[slot];
            if (!isEmpty(present) && present.getAmount() < most && present.isSimilar(item)) {
                int moved = Math.min(left, most - present.getAmount());
                slots[slot] = withAmount(present, present.getAmount() + moved);
                left -= moved;
            }
        }
        for (int slot = 0; slot < slots.length && left > 0; slot++) {
            if (isEmpty(slots[slot])) {
                int moved = Math.min(left, most);
                slots[slot] = withAmount(item, moved);
                left -= moved;
            }
        }
        return left <= 0 ? null : withAmount(item, left);
    }

    private static boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir() || item.getAmount() <= 0;
    }

    private static ItemStack withAmount(ItemStack item, int amount) {
        ItemStack copy = item.clone();
        copy.setAmount(amount);
        return copy;
    }
}
