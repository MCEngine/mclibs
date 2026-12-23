package io.github.mcengine.mclibs.common.discord;

import io.github.mcengine.mclibs.common.http.HttpCall;
import io.github.mcengine.mclibs.common.json.Json;
import io.github.mcengine.mclibs.common.json.JsonNode;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Checks the address, headers and body of the request that posts a message.
 */
class DiscordRequestsTest {

    private static final URI BASE = URI.create("https://discord.com/api/v10/");

    private static HttpCall webhook(DiscordMessage message) {
        return new DiscordRequests(BASE, new DiscordCredential.Webhook("12", "fake-token")).post(message);
    }

    @Test
    void aWebhookPostsToItsOwnAddress() {
        HttpCall call = webhook(DiscordMessage.of("hello"));

        assertEquals("POST", call.method());
        assertEquals("https://discord.com/api/v10/webhooks/12/fake-token", call.uri().toString());
        assertFalse(call.headers().containsKey("Authorization"));
        assertFalse(call.toString().contains("fake-token"), call.toString());
    }

    @Test
    void aBotPostsToItsChannel() {
        HttpCall call = new DiscordRequests(BASE, new DiscordCredential.Bot("fake-bot", "34")).post(DiscordMessage.of("hello"));

        assertEquals("https://discord.com/api/v10/channels/34/messages", call.uri().toString());
        assertEquals("Bot fake-bot", call.headers().get("Authorization"));
    }

    @Test
    void aPlainMessageMentionsNobodyAndOmitsWhatIsUnset() {
        assertEquals("{\"content\":\"hello\",\"allowed_mentions\":{\"parse\":[]}}", webhook(DiscordMessage.of("hello")).body());
    }

    @Test
    void everySetFieldIsSent() {
        JsonNode body = Json.parse(webhook(DiscordMessage.builder("ping").username("Bob").avatarUrl("https://a.test/b.png")
                .tts(true).allowedMentions(AllowedMentions.of(AllowedMentions.Kind.USERS)).build()).body());

        assertEquals("Bob", body.get("username").text());
        assertEquals("https://a.test/b.png", body.get("avatar_url").text());
        assertEquals("true", body.get("tts").text());
        assertEquals(List.of("users"), body.get("allowed_mentions").get("parse").raw());
    }

    @Test
    void playerTextCannotLeaveItsString() {
        String text = "}{\"injected\":true \\ \n \u0001";

        JsonNode body = Json.parse(webhook(DiscordMessage.of(text)).body());

        assertEquals(text, body.get("content").text());
        assertEquals(List.of("content", "allowed_mentions"), body.keys());
    }
}
