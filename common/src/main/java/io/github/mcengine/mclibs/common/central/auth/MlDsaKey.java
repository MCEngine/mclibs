package io.github.mcengine.mclibs.common.central.auth;

import java.util.Arrays;
import java.util.Base64;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An issued central key, {@code mcc_<uuid>.<seed>}: the key id the server
 * looks up and the 32-byte ML-DSA-65 seed, Base64url without padding.
 *
 * @param id   the key id
 * @param seed the 32-byte private key seed
 */
public record MlDsaKey(UUID id, byte[] seed) {

    /** The length of an ML-DSA seed, in bytes. */
    public static final int SEED_BYTES = 32;

    private static final Pattern FORMAT = Pattern.compile(
            "^mcc_([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})\\.([A-Za-z0-9_-]{43})$");

    /**
     * Copies the seed so the key cannot change after it is made.
     */
    public MlDsaKey {
        Objects.requireNonNull(id, "id");
        if (seed == null || seed.length != SEED_BYTES) {
            throw new IllegalArgumentException("An ML-DSA seed is " + SEED_BYTES + " bytes");
        }
        seed = seed.clone();
    }

    /** @return a copy of the seed */
    @Override
    public byte[] seed() {
        return seed.clone();
    }

    /**
     * @param raw an API key as configured
     * @return the issued key, or empty when the text is not one (such as a master key)
     */
    public static Optional<MlDsaKey> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        Matcher matcher = FORMAT.matcher(raw.trim());
        if (!matcher.matches()) {
            return Optional.empty();
        }
        byte[] seed = Base64.getUrlDecoder().decode(matcher.group(2));
        if (seed.length != SEED_BYTES) {
            return Optional.empty();
        }
        return Optional.of(new MlDsaKey(UUID.fromString(matcher.group(1)), seed));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof MlDsaKey key && id.equals(key.id) && Arrays.equals(seed, key.seed);
    }

    @Override
    public int hashCode() {
        return 31 * id.hashCode() + Arrays.hashCode(seed);
    }

    /** @return the seed is never printed */
    @Override
    public String toString() {
        return "MlDsaKey[id=" + id + "]";
    }
}
