package io.github.mcengine.mclibs.api.disk;

import java.util.List;
import java.util.Optional;

/**
 * The folder of one plugin. A path is relative to it, with {@code /} between its parts, such as
 * {@code tools/weather.json}. A path that leads out of the folder is refused with a {@link SecurityException}.
 *
 * <p>Every function blocks, so call it off the game threads. It throws {@link java.io.UncheckedIOException} when
 * the disk fails.</p>
 */
public interface DiskFolder {

    /**
     * Lists the files in a folder, without those in folders below it.
     *
     * @param folder The folder; empty for this one.
     * @return The paths of its files in the order of their names; empty when there is no such folder.
     */
    List<String> list(String folder);

    /**
     * Lists the folders in a folder, without those below them.
     *
     * @param folder The folder; empty for this one.
     * @return Their paths in the order of their names; empty when there is no such folder.
     */
    List<String> folders(String folder);

    /**
     * Reads a text file.
     *
     * @param path The file.
     * @return Its text; empty when there is no such file.
     */
    Optional<String> read(String path);

    /**
     * Writes a text file, in place of the one it replaces. Missing folders are made.
     *
     * @param path The file.
     * @param text Its text.
     */
    void write(String path, String text);

    /**
     * Deletes a file, if there is one.
     *
     * @param path The file.
     */
    void delete(String path);
}
