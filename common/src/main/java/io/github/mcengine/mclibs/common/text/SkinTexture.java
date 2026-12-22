package io.github.mcengine.mclibs.common.text;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Base64 texture value of a player head, as Mojang and head websites write
 * it: Base64 of a JSON object naming the skin URL.
 */
public final class SkinTexture {

    private static final Pattern URL_FIELD = Pattern.compile("\"url\"\\s*:\\s*\"([^\"]+)\"");

    private SkinTexture() {
    }

    /**
     * Reads the skin URL out of a texture value.
     *
     * @param base64 The texture value, with or without its padding; may be null.
     * @return The URL, empty when the value is not a texture.
     */
    public static Optional<URL> skinUrl(String base64) {
        if (base64 == null) {
            return Optional.empty();
        }
        try {
            String json = new String(Base64.getDecoder().decode(base64.strip()), StandardCharsets.UTF_8);
            Matcher matcher = URL_FIELD.matcher(json);
            return matcher.find() ? Optional.of(URI.create(matcher.group(1)).toURL()) : Optional.empty();
        } catch (IllegalArgumentException | MalformedURLException e) {
            return Optional.empty();
        }
    }

    /**
     * Writes a skin URL as a texture value.
     *
     * @param skin The skin URL.
     * @return The Base64 texture value.
     */
    public static String encode(URL skin) {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + skin + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
