package io.github.mcengine.mclibs.common.git;

import io.github.mcengine.mclibs.api.git.GitHost;
import io.github.mcengine.mclibs.api.git.GitPlatform;
import io.github.mcengine.mclibs.common.git.github.GitHubHost;
import io.github.mcengine.mclibs.common.git.gitlab.GitLabHost;
import io.github.mcengine.mclibs.common.http.HttpTransport;

/**
 * Chooses the {@link GitHost} of a cloud platform.
 */
public final class GitHosts {

    private GitHosts() {
    }

    /**
     * Builds the host of github.com or gitlab.com.
     *
     * @param platform  The platform.
     * @param transport Sends the requests.
     * @param token     The access token; null or blank to read anonymously.
     * @param userAgent The {@code User-Agent} sent with every request.
     * @return The host.
     */
    public static GitHost cloud(GitPlatform platform, HttpTransport transport, String token, String userAgent) {
        return switch (platform) {
            case GITHUB -> new GitHubHost(transport, GitHubHost.DEFAULT_BASE_URL, token, userAgent);
            case GITLAB -> new GitLabHost(transport, GitLabHost.DEFAULT_BASE_URL, token, userAgent);
        };
    }
}
