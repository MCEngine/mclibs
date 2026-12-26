package io.github.mcengine.mclibs.common.settings;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Encrypts secret settings with AES-256-GCM, so the database never holds one in plain text. Each
 * value is bound to its plugin and path.
 */
public final class SettingsCipher {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_BYTES = 32;
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    /**
     * @param key 32 bytes.
     */
    SettingsCipher(byte[] key) {
        if (key.length != KEY_BYTES) {
            throw new IllegalArgumentException("The key for settings needs " + KEY_BYTES + " bytes.");
        }
        this.key = new SecretKeySpec(key, "AES");
    }

    /**
     * Opens the key in a file, or makes one that only the user of the server can read.
     *
     * @param file The key file.
     * @return The cipher.
     * @throws IOException              When the file cannot be read or written.
     * @throws IllegalArgumentException When the file holds no key.
     */
    public static SettingsCipher open(Path file) throws IOException {
        if (Files.exists(file)) {
            return new SettingsCipher(Base64.getDecoder().decode(Files.readString(file).trim()));
        }
        byte[] key = new byte[KEY_BYTES];
        new SecureRandom().nextBytes(key);
        Files.createDirectories(file.getParent());
        FileAttribute<?>[] ownerOnly = FileSystems.getDefault().supportedFileAttributeViews().contains("posix")
                ? new FileAttribute<?>[] {PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))}
                : new FileAttribute<?>[0];
        Files.createFile(file, ownerOnly);
        Files.writeString(file, Base64.getEncoder().encodeToString(key));
        return new SettingsCipher(key);
    }

    /**
     * Encrypts a value.
     *
     * @param value  The value.
     * @param plugin The plugin it belongs to.
     * @param path   The path of the setting.
     * @return The encrypted value in Base64.
     */
    public String encrypt(String value, String plugin, String path) {
        byte[] nonce = new byte[NONCE_BYTES];
        this.random.nextBytes(nonce);
        try {
            byte[] encrypted = cipher(Cipher.ENCRYPT_MODE, nonce, plugin, path).doFinal(value.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(
                    ByteBuffer.allocate(NONCE_BYTES + encrypted.length).put(nonce).put(encrypted).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("The setting could not be encrypted, so it was not saved.", e);
        }
    }

    /**
     * Decrypts what {@link #encrypt} returned for the same plugin and path.
     *
     * @param stored The encrypted value.
     * @param plugin The plugin it belongs to.
     * @param path   The path of the setting.
     * @return The value.
     * @throws GeneralSecurityException When it was encrypted with another key, or changed by hand.
     */
    public String decrypt(String stored, String plugin, String path) throws GeneralSecurityException {
        try {
            ByteBuffer value = ByteBuffer.wrap(Base64.getDecoder().decode(stored));
            byte[] nonce = new byte[Math.min(NONCE_BYTES, value.remaining())];
            value.get(nonce);
            byte[] encrypted = new byte[value.remaining()];
            value.get(encrypted);
            return new String(cipher(Cipher.DECRYPT_MODE, nonce, plugin, path).doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new GeneralSecurityException("Not an encrypted setting.", e);
        }
    }

    private Cipher cipher(int mode, byte[] nonce, String plugin, String path) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(mode, this.key, new GCMParameterSpec(TAG_BITS, nonce));
        cipher.updateAAD((plugin + '|' + path).getBytes(StandardCharsets.UTF_8));
        return cipher;
    }
}
