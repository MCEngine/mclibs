package io.github.mcengine.mclibs.common;

import io.github.mcengine.mclibs.api.git.GitAddress;
import io.github.mcengine.mclibs.api.git.GitHost;
import io.github.mcengine.mclibs.api.git.GitPlatform;
import io.github.mcengine.mclibs.api.git.VersionCheck;
import io.github.mcengine.mclibs.common.git.GitHosts;
import io.github.mcengine.mclibs.common.git.VersionTags;
import io.github.mcengine.mclibs.common.git.github.GitHubHost;
import io.github.mcengine.mclibs.common.git.gitlab.GitLabHost;
import io.github.mcengine.mclibs.common.http.HttpTransport;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * The API of MCLibs for GitHub and GitLab: one entry to repositories, tags, releases and version
 * checks. Both services are read through the same {@link GitHost}. Every function is static.
 */
public final class MCLibsGitProvider {

    private MCLibsGitProvider() {
    }

    /**
     * Creates a reader of github.com or gitlab.com.
     * Returns at once; may be called on a game thread.
     *
     * @param platform  the hosting service
     * @param transport sends the requests, such as {@link MCLibsProvider#httpTransport}
     * @param token     the access token, or {@code null} for none; a private repository needs one
     * @param userAgent the {@code User-Agent} header
     * @return the host; its futures hold empty for what does not exist and fail on any other refusal
     */
    public static GitHost host(GitPlatform platform, HttpTransport transport, String token, String userAgent) {
        return GitHosts.cloud(platform, transport, token, userAgent);
    }

    /**
     * Creates a reader of GitHub at an address of your choice, such as GitHub Enterprise.
     * Returns at once; may be called on a game thread.
     *
     * @param transport sends the requests
     * @param baseUrl   the API address, usually {@link GitHubHost#DEFAULT_BASE_URL}
     * @param token     the access token, or {@code null} for none
     * @param userAgent the {@code User-Agent} header
     * @return the host; its futures hold empty for what does not exist and fail on any other refusal
     */
    public static GitHost gitHub(HttpTransport transport, String baseUrl, String token, String userAgent) {
        return new GitHubHost(transport, baseUrl, token, userAgent);
    }

    /**
     * Creates a reader of GitLab at an address of your choice, such as a self-managed server.
     * Returns at once; may be called on a game thread.
     *
     * @param transport sends the requests
     * @param baseUrl   the API address, usually {@link GitLabHost#DEFAULT_BASE_URL}
     * @param token     the access token, or {@code null} for none
     * @param userAgent the {@code User-Agent} header
     * @return the host; its futures hold empty for what does not exist and fail on any other refusal
     */
    public static GitHost gitLab(HttpTransport transport, String baseUrl, String token, String userAgent) {
        return new GitLabHost(transport, baseUrl, token, userAgent);
    }

    /**
     * Reads which repository a web address names.
     * Returns at once; may be called on a game thread.
     *
     * @param url the address, such as {@code https://github.com/owner/repository}; may be {@code null}
     * @return the repository, empty when the address is not one on github.com or gitlab.com
     */
    public static Optional<GitAddress> address(String url) {
        return GitAddress.parse(url);
    }

    /**
     * Finds the newest released version among the tags of a repository. The {@code v} before a version
     * is removed, and tags that are no finished version, such as {@code v2.0.0-beta}, are left out.
     * Returns at once; may be called on a game thread.
     *
     * @param host    reads the repository
     * @param project the full path, such as {@code owner/repository}
     * @return a future holding the version, empty when no tag names one or the repository is not visible;
     *         it fails when the host refuses or cannot be reached
     */
    public static CompletableFuture<Optional<String>> latestVersion(GitHost host, String project) {
        return VersionTags.latest(host, project);
    }

    /**
     * Compares an installed version with the newest tag of its repository, as {@link #latestVersion}
     * finds it. Opens and closes its own connection.
     * Starts an HTTP client; call it off the game thread.
     *
     * @param repository where the tags are
     * @param token      the access token, or {@code null} for none; a private repository needs one
     * @param installed  the version in use, usually the one in {@code plugin.yml}
     * @return a future holding both versions; it fails when the host refuses or cannot be reached
     */
    public static CompletableFuture<VersionCheck> checkVersion(GitAddress repository, String token, String installed) {
        return VersionTags.check(repository, token, installed);
    }
}
