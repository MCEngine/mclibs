package io.github.mcengine.mclibs.bukkit.item;

import io.github.mcengine.mclibs.common.text.SkinTexture;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;

import java.net.URL;
import java.util.Optional;
import java.util.UUID;

/**
 * Puts Base64 texture values on player heads and reads them back.
 */
public final class SkullTextures {

    private SkullTextures() {
    }

    /**
     * Creates a player head.
     *
     * @param base64 The texture value; a value that is not a texture leaves a plain head.
     * @return The head.
     */
    public static ItemStack createHead(String base64) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta meta && apply(meta, base64)) {
            head.setItemMeta(meta);
        }
        return head;
    }

    /**
     * Puts a texture on a head's meta.
     *
     * @param meta   The meta; unchanged when the texture is not usable.
     * @param base64 The texture value.
     * @return True when it was applied.
     */
    public static boolean apply(SkullMeta meta, String base64) {
        Optional<URL> skin = SkinTexture.skinUrl(base64);
        if (skin.isEmpty()) {
            return false;
        }
        PlayerProfile profile = Bukkit.createPlayerProfile(UUID.randomUUID());
        try {
            profile.getTextures().setSkin(skin.get());
        } catch (IllegalArgumentException e) {
            // The server only takes skins hosted by Mojang.
            return false;
        }
        meta.setOwnerProfile(profile);
        return true;
    }

    /**
     * Reads the texture value of a head.
     *
     * @param meta The head's meta.
     * @return The texture value, empty when the head has no skin.
     */
    public static Optional<String> read(SkullMeta meta) {
        return Optional.ofNullable(meta.getOwnerProfile())
                .map(profile -> profile.getTextures().getSkin())
                .map(SkinTexture::encode);
    }
}
