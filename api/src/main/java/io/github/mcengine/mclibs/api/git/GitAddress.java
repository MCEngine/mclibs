package io.github.mcengine.mclibs.api.git;

import java.net.URI;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Where a repository is: the hosting service and the project on it.
 *
 * @param platform The hosting service.
 * @param project  The full path, such as {@code owner/repository}.
 */
public record GitAddress(GitPlatform platform, String project) {

    /** A GitHub project has one owner; a GitLab project may sit in nested groups. */
    private static final Pattern GITHUB_PROJECT = Pattern.compile("[\\w.-]+/[\\w.-]+");
    private static final Pattern GITLAB_PROJECT = Pattern.compile("[\\w.-]+(/[\\w.-]+)+");

    /**
     * Reads the address of a repository's web page.
     *
     * @param url The page, such as {@code https://github.com/owner/repository}; may be null.
     * @return The address, empty when it is not a repository on github.com or gitlab.com.
     */
    public static Optional<GitAddress> parse(String url) {
        URI uri;
        try {
            uri = URI.create(url == null ? "" : url.strip());
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getPath() == null) {
            return Optional.empty();
        }
        String project = uri.getPath().replaceAll("^/+|/+$", "").replaceFirst("\\.git$", "");
        for (GitPlatform platform : GitPlatform.values()) {
            if (platform.domain().equalsIgnoreCase(uri.getHost()) && projectPattern(platform).matcher(project).matches()) {
                return Optional.of(new GitAddress(platform, project));
            }
        }
        return Optional.empty();
    }

    private static Pattern projectPattern(GitPlatform platform) {
        return platform == GitPlatform.GITHUB ? GITHUB_PROJECT : GITLAB_PROJECT;
    }

    /** {@return the address of the repository's web page} */
    public String url() {
        return "https://" + this.platform.domain() + "/" + this.project;
    }
}
