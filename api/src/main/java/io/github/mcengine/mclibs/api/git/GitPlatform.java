package io.github.mcengine.mclibs.api.git;

/**
 * The Git hosting services in the cloud that MCLibs reads.
 */
public enum GitPlatform {

    /** github.com. */
    GITHUB("github.com", "GITHUB_TOKEN"),

    /** gitlab.com. */
    GITLAB("gitlab.com", "GITLAB_TOKEN");

    private final String domain;
    private final String tokenVariable;

    GitPlatform(String domain, String tokenVariable) {
        this.domain = domain;
        this.tokenVariable = tokenVariable;
    }

    /** {@return the domain of its web pages} */
    public String domain() {
        return this.domain;
    }

    /** {@return the environment variable that usually holds its access token} */
    public String tokenVariable() {
        return this.tokenVariable;
    }
}
