package io.github.mcengine.mclibs.common.git;

import io.github.mcengine.mclibs.common.http.HttpCall;
import io.github.mcengine.mclibs.common.http.HttpResult;
import io.github.mcengine.mclibs.common.http.HttpTransport;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Answers recorded addresses and 404 for every other one.
 */
public final class FakeGitServer implements HttpTransport {

    /**
     * The requests received.
     */
    private final List<HttpCall> calls = new ArrayList<>();

    /**
     * The answers, by address.
     */
    private final Map<String, HttpResult> answers = new HashMap<>();

    public FakeGitServer on(String address, String body) {
        return on(address, body, Map.of());
    }

    public FakeGitServer on(String address, String body, Map<String, List<String>> headers) {
        this.answers.put(address, new HttpResult(200, headers, body.getBytes(StandardCharsets.UTF_8), null));
        return this;
    }

    /** {@return the requests received} */
    public List<HttpCall> calls() {
        return this.calls;
    }

    @Override
    public CompletableFuture<HttpResult> send(HttpCall call) {
        this.calls.add(call);
        return CompletableFuture.completedFuture(
                this.answers.getOrDefault(call.uri().toString(), new HttpResult(404, Map.of(), null, null)));
    }
}
