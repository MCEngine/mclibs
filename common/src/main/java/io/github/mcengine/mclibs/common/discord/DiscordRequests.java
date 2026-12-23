package io.github.mcengine.mclibs.common.discord;

import io.github.mcengine.mclibs.common.http.HttpCall;
import io.github.mcengine.mclibs.common.json.Json;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the HTTP request that posts a message: address, headers and JSON body.
 */
final class DiscordRequests {

    /**
     * Identifies the client in the form Discord asks API clients to use.
     */
    private static final String USER_AGENT = "DiscordBot (https://github.com/MCEngine/plugin-libs, 1.0)";

    /**
     * The address messages are posted to. A webhook's holds its token, so it is
     * never logged.
     */
    private final URI endpoint;

    /**
     * The headers of every request.
     */
    private final Map<String, String> headers;

    /**
     * Prepares the address and headers.
     *
     * @param baseUri    the Discord API root
     * @param credential the credential to post with
     */
    DiscordRequests(URI baseUri, DiscordCredential credential) {
        String root = baseUri.toString().replaceAll("/+$", "");
        Map<String, String> fixed = new LinkedHashMap<>();
        fixed.put("Content-Type", "application/json");
        fixed.put("User-Agent", USER_AGENT);
        this.endpoint = switch (credential) {
            case DiscordCredential.Webhook webhook ->
                    URI.create(root + "/webhooks/" + webhook.id() + "/" + webhook.token());
            case DiscordCredential.Bot bot -> {
                fixed.put("Authorization", "Bot " + bot.token());
                yield URI.create(root + "/channels/" + bot.channelId() + "/messages");
            }
        };
        this.headers = Map.copyOf(fixed);
    }

    /**
     * Builds the request for one message.
     *
     * @param message the message
     * @return the request
     */
    HttpCall post(DiscordMessage message) {
        return HttpCall.post(this.endpoint, this.headers, body(message));
    }

    /**
     * Encodes a message. {@code allowed_mentions} is always there: without it
     * Discord resolves every mention the text happens to contain.
     *
     * @param message the message
     * @return the JSON text
     */
    private static String body(DiscordMessage message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("content", message.content());
        if (message.username() != null) {
            body.put("username", message.username());
        }
        if (message.avatarUrl() != null) {
            body.put("avatar_url", message.avatarUrl());
        }
        if (message.tts()) {
            body.put("tts", true);
        }
        List<String> mentions = message.allowedMentions().parse().stream().map(AllowedMentions.Kind::wireName).toList();
        body.put("allowed_mentions", Map.of("parse", mentions));
        return Json.write(body);
    }
}
