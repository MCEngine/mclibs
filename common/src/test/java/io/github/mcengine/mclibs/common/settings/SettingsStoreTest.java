package io.github.mcengine.mclibs.common.settings;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

/** Runs on SQLite, and on each other database whose address is in the environment. */
class SettingsStoreTest {

    @TempDir
    Path folder;

    @TestFactory
    List<DynamicTest> everyStoreKeepsSettings() {
        return Stream.of(
                Optional.of(dynamicTest("sqlite", () -> check(new SqlSettingsStore("org.sqlite.JDBC",
                        "jdbc:sqlite:" + this.folder.resolve("settings.db"), null, null)))),
                store("MCLIBS_TEST_POSTGRES", url -> new SqlSettingsStore("org.postgresql.Driver", url, null, null)),
                store("MCLIBS_TEST_MYSQL", url -> new SqlSettingsStore("com.mysql.cj.jdbc.Driver", url, null, null)),
                store("MCLIBS_TEST_MARIADB", url -> new SqlSettingsStore("com.mysql.cj.jdbc.Driver", url, null, null)),
                store("MCLIBS_TEST_MONGO", url -> new MongoSettingsStore(url, "mclibs_test")))
                .flatMap(Optional::stream).toList();
    }

    private static Optional<DynamicTest> store(String variable, Function<String, SettingsStore> open) {
        return Optional.ofNullable(System.getenv(variable))
                .map(url -> dynamicTest(variable, () -> check(open.apply(url))));
    }

    private static void check(SettingsStore store) {
        store.read("Shop").keySet().forEach(path -> store.delete("Shop", path));
        store.write("Shop", "a.b", "1");
        store.write("Shop", "a.b", "\"ü\"");
        store.write("Shop", "a.c.d", "2");
        store.write("Shop", "a_c.d", "3");
        store.write("Other", "a.b", "4");
        assertEquals(Map.of("a.b", "\"ü\"", "a.c.d", "2", "a_c.d", "3"), store.read("Shop"));

        store.write("Shop", "a", "{}");
        assertEquals(Map.of("a", "{}", "a_c.d", "3"), store.read("Shop"), "a block replaces what was below it");
        store.delete("Shop", "a");
        assertEquals(Map.of("a_c.d", "3"), store.read("Shop"));
        assertEquals("4", store.read("Other").get("a.b"));
    }
}
