package io.github.mcengine.mclibs.api.disk;

/**
 * The only way to files on the disk. MCAgents implements it and registers it with the services manager of
 * the server. Every plugin may use it, and each one reaches only its own folder, {@code plugins/{name}/}.
 * Data belongs in a database: this is for files that a person edits.
 */
public interface DiskAccess {

    /**
     * Opens the folder of the plugin whose class calls this function.
     *
     * @return Its folder.
     * @throws IllegalStateException When no plugin calls it.
     */
    DiskFolder open();
}
