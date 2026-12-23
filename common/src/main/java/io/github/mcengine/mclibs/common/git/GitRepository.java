package io.github.mcengine.mclibs.common.git;

/**
 * One repository a search found.
 *
 * @param path        The full path, such as {@code owner/repository}.
 * @param name        The repository's own name.
 * @param owner       The user, organization or group it belongs to.
 * @param description The description; may be empty.
 * @param url         The address of its page.
 * @param stars       The star count; -1 when the host does not say.
 */
public record GitRepository(String path, String name, String owner, String description, String url, long stars) {
}
