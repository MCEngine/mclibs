package io.github.mcengine.mclibs.common.git;

/**
 * One file attached to a release.
 *
 * @param name The file name.
 * @param url  Where {@link GitHost#download(String)} fetches it.
 * @param size The size in bytes; -1 when the host does not say.
 */
public record GitAsset(String name, String url, long size) {
}
