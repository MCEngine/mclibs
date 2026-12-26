package io.github.mcengine.mclibs.common.settings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.security.GeneralSecurityException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SettingsCipherTest {

    @TempDir
    Path folder;

    @Test
    void onlyTheSameKeyPluginAndPathDecrypt() throws IOException, GeneralSecurityException {
        Path file = this.folder.resolve("settings.key");
        String stored = SettingsCipher.open(file).encrypt("hunter2", "Shop", "token");
        assertEquals("hunter2", SettingsCipher.open(file).decrypt(stored, "Shop", "token"));

        SettingsCipher same = SettingsCipher.open(file);
        SettingsCipher other = SettingsCipher.open(this.folder.resolve("other.key"));
        assertThrows(GeneralSecurityException.class, () -> same.decrypt(stored, "Other", "token"));
        assertThrows(GeneralSecurityException.class, () -> same.decrypt(stored, "Shop", "password"));
        assertThrows(GeneralSecurityException.class, () -> other.decrypt(stored, "Shop", "token"));
    }
}
