package io.github.mcengine.mclibs.common.git;

import io.github.mcengine.mclibs.api.git.GitAddress;
import io.github.mcengine.mclibs.api.git.GitHost;
import io.github.mcengine.mclibs.api.git.GitTag;
import io.github.mcengine.mclibs.api.git.VersionCheck;
import io.github.mcengine.mclibs.common.http.JdkHttpTransport;
import io.github.mcengine.mclibs.common.version.VersionComparator;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/**
 * Reads the released versions out of a repository's tags, such as {@code v1.2.0}.
 */
public final class VersionTags {

    /** Only finished versions; {@code v2.0.0-beta} and {@code nightly} are no update to offer. */
    private static final Pattern RELEASE = Pattern.compile("[vV]?(\\d+(?:\\.\\d+)*)");

    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    private static final String USER_AGENT = "MCLibs";

    private VersionTags() {
    }

    /**
     * Finds the newest released version, whatever the host's order is.
     *
     * @param host    Reads the repository.
     * @param project The project.
     * @return A future completing with the version without its {@code v}, or empty when no tag names one.
     */
    public static CompletableFuture<Optional<String>> latest(GitHost host, String project) {
        return host.tags(project).thenApply(VersionTags::newest);
    }

    /**
     * Compares an installed version with the newest one.
     *
     * @param host      Reads the repository.
     * @param project   The project.
     * @param installed The version in use.
     * @return A future completing with both versions.
     */
    public static CompletableFuture<VersionCheck> check(GitHost host, String project, String installed) {
        return latest(host, project).thenApply(latest -> new VersionCheck(installed, latest,
                latest.isPresent() && VersionComparator.isNewer(latest.get(), installed)));
    }

    /**
     * Compares an installed version with the newest one, over a connection of its own.
     *
     * @param address   The repository.
     * @param token     The access token; null or blank to read anonymously.
     * @param installed The version in use.
     * @return A future completing with both versions.
     */
    public static CompletableFuture<VersionCheck> check(GitAddress address, String token, String installed) {
        JdkHttpTransport transport = new JdkHttpTransport(TIMEOUT);
        GitHost host = GitHosts.cloud(address.platform(), transport, token, USER_AGENT);
        return check(host, address.project(), installed).whenComplete((result, error) -> transport.close());
    }

    private static Optional<String> newest(List<GitTag> tags) {
        return tags.stream().map(tag -> RELEASE.matcher(tag.name())).filter(tag -> tag.matches())
                .map(tag -> tag.group(1)).max(VersionComparator.INSTANCE);
    }
}
