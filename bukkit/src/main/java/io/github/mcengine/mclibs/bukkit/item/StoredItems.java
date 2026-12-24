package io.github.mcengine.mclibs.bukkit.item;

import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Turns item slots into text for a database, and back.
 *
 * <p>The text is the Base64 of a compressed Bukkit object stream. Whoever can
 * write to a shared database can write any stream, so reading one creates only
 * the classes an item is made of and stops at a size limit.</p>
 */
public final class StoredItems {

    /** The largest object stream, far above a page full of written books. */
    private static final long MAX_BYTES = 128L * 1024 * 1024;

    /** What Bukkit writes for an item: its wrapper around maps, lists and plain values. */
    private static final ObjectInputFilter STREAM_CLASSES = ObjectInputFilter.Config.createFilter(
            "maxbytes=" + MAX_BYTES + ";maxdepth=200;maxarray=16777216;"
                    + "org.bukkit.util.io.*;com.google.common.collect.*;java.util.*;java.lang.*;java.math.*;java.time.*;!*");

    private StoredItems() {
    }

    /** Bukkit rebuilds the item from its wrapper, and Java then asks for the class of the item too. */
    private static ObjectInputFilter.Status checkClass(ObjectInputFilter.FilterInfo info) {
        Class<?> type = info.serialClass();
        return type != null && ConfigurationSerializable.class.isAssignableFrom(type)
                ? ObjectInputFilter.Status.ALLOWED
                : STREAM_CLASSES.checkInput(info);
    }

    /**
     * @param items the slots; null for an empty one
     * @return the text to store
     * @throws IllegalStateException when an item can't be written
     */
    public static String encode(ItemStack[] items) {
        return encodeObjects(items);
    }

    /**
     * @param contents what {@link #encode} answered; null or empty for nothing stored
     * @param maxSlots the most slots the text may hold
     * @return the slots; null for an empty one
     * @throws IllegalStateException when the text is no stored items
     */
    public static ItemStack[] decode(String contents, int maxSlots) {
        Object[] objects = contents == null || contents.isEmpty() ? new Object[0] : decodeObjects(contents, maxSlots);
        ItemStack[] items = new ItemStack[objects.length];
        for (int i = 0; i < objects.length; i++) {
            if (objects[i] != null && !(objects[i] instanceof ItemStack)) {
                throw new IllegalStateException("Slot " + i + " holds no item");
            }
            items[i] = (ItemStack) objects[i];
        }
        return items;
    }

    static String encodeObjects(Object[] slots) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (BukkitObjectOutputStream out = new BukkitObjectOutputStream(new GZIPOutputStream(bytes))) {
            out.writeInt(slots.length);
            for (Object slot : slots) {
                out.writeObject(slot);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not write the items", e);
        }
        return Base64.getEncoder().encodeToString(bytes.toByteArray());
    }

    static Object[] decodeObjects(String contents, int maxSlots) {
        try (BukkitObjectInputStream in = new BukkitObjectInputStream(
                new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(contents))))) {
            in.setObjectInputFilter(StoredItems::checkClass);
            int length = in.readInt();
            if (length < 0 || length > maxSlots) {
                throw new IllegalStateException("The stored items have " + length + " slots, more than " + maxSlots);
            }
            Object[] slots = new Object[length];
            for (int i = 0; i < length; i++) {
                slots[i] = in.readObject();
            }
            return slots;
        } catch (IOException | ClassNotFoundException | IllegalArgumentException e) {
            throw new IllegalStateException("Could not read the stored items", e);
        }
    }
}
