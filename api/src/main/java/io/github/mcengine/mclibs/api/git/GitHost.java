package io.github.mcengine.mclibs.api.git;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Reads repositories, tags and releases from a Git hosting service.
 *
 * <p>A project is the repository's full path, such as {@code owner/repository}.
 * No method blocks. Something that does not exist is an empty result. Every
 * other refusal fails the future with a
 * {@code HttpStatusException}, and an
 * unreadable answer fails it with an {@link IllegalArgumentException}.</p>
 */
public interface GitHost {

    /**
     * Searches repositories.
     *
     * @param query The search text, with any qualifier the host understands.
     * @param limit The most repositories wanted; hosts return at most 100.
     * @return A future completing with the repositories found.
     */
    CompletableFuture<List<GitRepository>> search(String query, int limit);

    /**
     * Gets the newest release.
     *
     * @param project The project.
     * @return A future completing with the release, or empty when there is none.
     */
    CompletableFuture<Optional<GitRelease>> latestRelease(String project);

    /**
     * Gets the release of one tag.
     *
     * @param project The project.
     * @param tag     The tag.
     * @return A future completing with the release, or empty when there is none.
     */
    CompletableFuture<Optional<GitRelease>> release(String project, String tag);

    /**
     * Gets every tag, in the host's order.
     *
     * @param project The project.
     * @return A future completing with the tags; empty when the project does not exist.
     */
    CompletableFuture<List<GitTag>> tags(String project);

    /**
     * Reads one file of a repository as text.
     *
     * @param project The project.
     * @param ref     The tag, branch or commit.
     * @param path    The file's path from the repository root.
     * @return A future completing with the text, or empty when there is no such file.
     */
    CompletableFuture<Optional<String>> file(String project, String ref, String path);

    /**
     * Reads the README of a repository as text.
     *
     * @param project The project.
     * @param ref     The tag, branch or commit.
     * @return A future completing with the text, or empty when there is none.
     */
    CompletableFuture<Optional<String>> readme(String project, String ref);

    /**
     * Downloads a release asset. The token goes only to the host itself, so an
     * asset stored elsewhere is fetched without it.
     *
     * @param url The {@link GitAsset#url()}.
     * @return A future completing with the bytes of the file.
     */
    CompletableFuture<byte[]> download(String url);

    /**
     * Gets how many requests the host still accepts.
     *
     * @return A future completing with the limit.
     */
    CompletableFuture<GitRateLimit> rateLimit();
}
