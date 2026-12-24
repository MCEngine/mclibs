package io.github.mcengine.mclibs.api.git;

import java.util.Optional;

/**
 * An installed version beside the newest one its repository has a tag for.
 *
 * @param installed       The version in use.
 * @param latest          The newest version without the {@code v} of its tag. Empty when no tag names a
 *                        version, and when the repository does not exist or is private and the token is
 *                        missing, because the hosts answer those the same way.
 * @param updateAvailable Whether the newest version is newer than the installed one.
 */
public record VersionCheck(String installed, Optional<String> latest, boolean updateAvailable) {
}
