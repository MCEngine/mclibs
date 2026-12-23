package io.github.mcengine.mclibs.common.git;

/**
 * One tag of a repository.
 *
 * @param name The tag name.
 * @param sha  The commit it points at.
 */
public record GitTag(String name, String sha) {
}
