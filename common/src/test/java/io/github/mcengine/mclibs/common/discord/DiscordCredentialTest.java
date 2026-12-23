package io.github.mcengine.mclibs.common.discord;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verifies credential validation and redaction.
 *
 * <p>Records generate a {@code toString()} that prints every component, which
 * for a credential means printing the token. Both forms override it, and this
 * class is what keeps that override from being deleted by accident.
 */
class DiscordCredentialTest {

    /** An obviously fake token; never a realistic-looking one, per policy. */
    private static final String FAKE_TOKEN = "fake-token-value";

    /**
     * The webhook token must not survive into a string representation.
     */
    @Test
    @DisplayName("webhook toString redacts the token")
    void webhookToStringRedactsToken() {
        String text = new DiscordCredential.Webhook("123456789012345678", FAKE_TOKEN).toString();

        assertFalse(text.contains(FAKE_TOKEN), text);
        assertEquals("Webhook[id=123456789012345678, token=***]", text);
    }

    /**
     * The bot token must not survive into a string representation either.
     */
    @Test
    @DisplayName("bot toString redacts the token")
    void botToStringRedactsToken() {
        String text = new DiscordCredential.Bot(FAKE_TOKEN, "42").toString();

        assertFalse(text.contains(FAKE_TOKEN), text);
        assertEquals("Bot[channelId=42, token=***]", text);
    }

    /**
     * The kind label is safe to log and names the credential form.
     */
    @Test
    @DisplayName("reports a credential-free kind label")
    void reportsKind() {
        assertEquals("webhook", new DiscordCredential.Webhook("1", FAKE_TOKEN).kind());
        assertEquals("bot", new DiscordCredential.Bot(FAKE_TOKEN, "42").kind());
    }

    /**
     * A malformed id would build a URL that cannot work; reject it at
     * construction rather than at the transport.
     */
    @Test
    @DisplayName("rejects a non-numeric or empty id")
    void rejectsMalformedWebhookId() {
        assertThrows(IllegalArgumentException.class,
                () -> new DiscordCredential.Webhook("not-a-snowflake", FAKE_TOKEN));
        assertThrows(IllegalArgumentException.class,
                () -> new DiscordCredential.Webhook("", FAKE_TOKEN));
        assertThrows(IllegalArgumentException.class,
                () -> new DiscordCredential.Bot(FAKE_TOKEN, "general"));
    }

    /**
     * A blank token is a configuration mistake worth catching immediately.
     */
    @Test
    @DisplayName("rejects a blank token")
    void rejectsBlankToken() {
        assertThrows(IllegalArgumentException.class,
                () -> new DiscordCredential.Webhook("1", "   "));
        assertThrows(IllegalArgumentException.class,
                () -> new DiscordCredential.Bot("", "42"));
    }

    /**
     * Null components are caught with a named parameter rather than a later
     * {@code NullPointerException} from somewhere else.
     */
    @Test
    @DisplayName("rejects null components")
    void rejectsNullComponents() {
        assertThrows(NullPointerException.class,
                () -> new DiscordCredential.Webhook(null, FAKE_TOKEN));
        assertThrows(NullPointerException.class,
                () -> new DiscordCredential.Bot(null, "42"));
    }
}
