package io.github.mcengine.mclibs.common.git;

import java.util.List;

/**
 * One release of a repository.
 *
 * @param name        The title; may be empty.
 * @param tag         The tag it was made from.
 * @param body        The release notes; may be empty.
 * @param publishedAt When it was published, as ISO-8601 text; may be empty.
 * @param assets      The attached files.
 */
public record GitRelease(String name, String tag, String body, String publishedAt, List<GitAsset> assets) {

    /**
     * Copies the assets.
     */
    public GitRelease {
        assets = List.copyOf(assets);
    }
}
