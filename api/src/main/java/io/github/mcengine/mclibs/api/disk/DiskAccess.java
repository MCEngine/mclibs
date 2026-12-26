package io.github.mcengine.mclibs.api.disk;

/**
 * The only way to files on the disk. MCAgents implements it and registers it with the services manager of
 * the server. It decides which plugins may use it; every other plugin keeps its data in a database.
 */
public interface DiskAccess {

    /**
     * Opens the folder of the plugin whose class calls this function.
     *
     * @return Its folder.
     * @throws SecurityException When MCAgents does not let that plugin use the disk.
     */
    DiskFolder open();
}
