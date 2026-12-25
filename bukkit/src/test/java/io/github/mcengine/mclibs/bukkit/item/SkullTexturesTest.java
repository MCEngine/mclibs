package io.github.mcengine.mclibs.bukkit.item;

import org.junit.jupiter.api.Test;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class SkullTexturesTest {

    private static URL skin(String hash) throws MalformedURLException {
        return URI.create("http://textures.minecraft.net/texture/" + hash).toURL();
    }

    @Test
    void headsWithTheSameSkinHaveTheSameOwner() throws MalformedURLException {
        assertEquals(SkullTextures.profileId(skin("abc")), SkullTextures.profileId(skin("abc")));
        assertNotEquals(SkullTextures.profileId(skin("abc")), SkullTextures.profileId(skin("def")));
    }
}
