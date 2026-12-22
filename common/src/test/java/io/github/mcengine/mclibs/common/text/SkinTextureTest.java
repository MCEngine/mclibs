package io.github.mcengine.mclibs.common.text;

import org.junit.jupiter.api.Test;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.Optional;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SkinTextureTest {

    @Test
    void readsBackWhatItWrites() throws MalformedURLException {
        URL skin = URI.create("http://textures.minecraft.net/texture/abc").toURL();
        String encoded = SkinTexture.encode(skin);

        assertEquals(Optional.of(skin), SkinTexture.skinUrl(encoded));
        assertEquals(Optional.of(skin), SkinTexture.skinUrl(" " + encoded.replace("=", "") + " "));
    }

    @Test
    void anythingElseIsNoTexture() {
        assertEquals(Optional.empty(), SkinTexture.skinUrl(null));
        assertEquals(Optional.empty(), SkinTexture.skinUrl(""));
        assertEquals(Optional.empty(), SkinTexture.skinUrl("not base64!"));
        assertEquals(Optional.empty(), SkinTexture.skinUrl("e30="));
    }

    @Test
    void describesTheRootCause() {
        assertEquals("disk full", ErrorText.of(new CompletionException(new IllegalStateException("disk full"))));
        assertEquals("NullPointerException", ErrorText.of(new NullPointerException()));
    }
}
