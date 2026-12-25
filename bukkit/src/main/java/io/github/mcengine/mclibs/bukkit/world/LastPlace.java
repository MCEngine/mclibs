package io.github.mcengine.mclibs.bukkit.world;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import java.util.Optional;

/**
 * Where a player left the server. The server puts a player whose world is not loaded at the
 * spawn of the main world, so a plugin that unloads worlds can bring the player back with this.
 * It is kept in the player's own data on this server. Call on the player's thread.
 *
 * @param worldName the name of the world
 * @param x         the x coordinate
 * @param y         the y coordinate
 * @param z         the z coordinate
 * @param yaw       the yaw
 * @param pitch     the pitch
 */
public record LastPlace(String worldName, double x, double y, double z, float yaw, float pitch) {

    private static final NamespacedKey KEY = new NamespacedKey("mclibs", "last_place");

    /** The name comes last, because it may hold any character. */
    private static final int PARTS = 6;

    /**
     * Notes where a player is. Call it when the player quits.
     *
     * @param player the player
     */
    public static void remember(Player player) {
        Location at = player.getLocation();
        player.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, String.join(";",
                Double.toString(at.getX()), Double.toString(at.getY()), Double.toString(at.getZ()),
                Float.toString(at.getYaw()), Float.toString(at.getPitch()), player.getWorld().getName()));
    }

    /**
     * Call it when the player joins.
     *
     * @param player the player
     * @return the place, when the player left in a world that is not loaded now
     */
    public static Optional<LastPlace> missed(Player player) {
        String stored = player.getPersistentDataContainer().get(KEY, PersistentDataType.STRING);
        return Optional.ofNullable(stored).flatMap(LastPlace::parse)
                .filter(place -> Bukkit.getWorld(place.worldName()) == null);
    }

    /**
     * Drops the noted place.
     *
     * @param player the player
     */
    public static void forget(Player player) {
        player.getPersistentDataContainer().remove(KEY);
    }

    /**
     * @param world the loaded world
     * @return this place in it
     */
    public Location at(World world) {
        return new Location(world, x, y, z, yaw, pitch);
    }

    private static Optional<LastPlace> parse(String stored) {
        String[] parts = stored.split(";", PARTS);
        if (parts.length < PARTS) {
            return Optional.empty();
        }
        try {
            return Optional.of(new LastPlace(parts[5], Double.parseDouble(parts[0]), Double.parseDouble(parts[1]),
                    Double.parseDouble(parts[2]), Float.parseFloat(parts[3]), Float.parseFloat(parts[4])));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
