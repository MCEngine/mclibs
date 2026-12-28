package io.github.mcengine.mclibs.common.log;

import io.github.mcengine.mclibs.api.log.LogActor;
import io.github.mcengine.mclibs.api.log.LogCategory;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.api.log.LogSeverity;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginLogTest {

    private static final UUID STEVE = UUID.randomUUID();

    /** Public, because the watched one is a proxy of it. */
    public interface Shop {
        CompletableFuture<Integer> price(String item);

        CompletableFuture<Void> setPrice(String item, int price);

        int count();

        void close();
    }

    private static final class MemoryShop implements Shop {
        private final CompletableFuture<Void> change = new CompletableFuture<>();

        @Override
        public CompletableFuture<Integer> price(String item) {
            return CompletableFuture.completedFuture(5);
        }

        @Override
        public CompletableFuture<Void> setPrice(String item, int price) {
            return this.change;
        }

        @Override
        public int count() {
            throw new UnsupportedOperationException("jdbc:mysql://10.0.0.1/shop");
        }

        @Override
        public void close() {
            // Nothing is open.
        }
    }

    private final List<LogEntry> entries = new ArrayList<>();
    private final PluginLog log = PluginLog.to(this.entries::add);
    private final MemoryShop storage = new MemoryShop();
    private final Shop shop = this.log.observe(Shop.class, this.storage, (method, arguments, answer) -> method.equals("setPrice")
            ? LogDraft.audit("price.changed").with("item", arguments[0]).with("after", arguments[1]) : null);

    @Test
    void aChangeSaysWhoMadeItAlsoWhenTheDatabaseAnswersOnAnotherThread() {
        List<String> then = new ArrayList<>();
        LogContext.start(LogActor.player(STEVE, "Steve")).run(() ->
                this.shop.setPrice("stone", 7).thenRun(() -> then.add(LogContext.current().actor().name())));
        assertTrue(this.entries.isEmpty());
        CompletableFuture.runAsync(() -> this.storage.change.complete(null)).join();

        LogEntry changed = this.entries.getFirst();
        assertEquals("price.changed", changed.type());
        assertEquals(LogCategory.AUDIT, changed.category());
        assertEquals("Steve", changed.actor().name());
        assertEquals("{item=stone, after=7, result=done}", changed.attributes().toString());
        assertEquals(List.of("Steve"), then);
        assertEquals(LogActor.SERVER, LogContext.current().actor());
    }

    @Test
    void aRefusalSaysWhyAndABrokenDatabaseHidesItsText() {
        CompletableFuture<Void> refused = this.shop.setPrice("stone", -1);
        this.storage.change.completeExceptionally(new IllegalArgumentException("A price is above 0."));
        assertThrows(Exception.class, refused::join);
        assertEquals(1, this.entries.size());
        assertEquals("A price is above 0.", this.entries.getFirst().attributes().get("reason"));

        assertThrows(UnsupportedOperationException.class, this.shop::count);
        assertThrows(UnsupportedOperationException.class, this.shop::count);
        assertEquals(2, this.entries.size(), "the same failure is told once a minute");
        assertEquals("storage.failed", this.entries.getLast().type());
        assertFalse(this.entries.getLast().attributes().toString().contains("10.0.0.1"));
    }

    @Test
    void onePaymentIsOneEntryForEachPlayer() {
        UUID alex = UUID.randomUUID();
        Shop paid = this.log.observe(Shop.class, this.storage, (method, arguments, answer) ->
                LogDraft.audit("money.sent").player(STEVE).also(LogDraft.audit("money.received").player(alex)));
        paid.price("stone").join();
        assertEquals(List.of(STEVE, alex), this.entries.stream().map(LogEntry::playerId).toList());
        assertTrue(this.entries.stream().allMatch(entry -> "done".equals(entry.attributes().get("result"))));
    }

    @Test
    void readingIsOnlyCounted() {
        assertEquals(5, this.shop.price("stone").join());
        this.shop.close();
        assertTrue(this.entries.isEmpty());
        assertEquals("1", this.log.drainStorageStats().get("calls"));
        assertTrue(this.log.drainStorageStats().isEmpty());
    }

    @Test
    void aDescriberThatFailsDoesNotReachThePlugin() {
        Shop broken = this.log.observe(Shop.class, this.storage, (method, arguments, answer) -> {
            throw new ClassCastException();
        });
        assertEquals(5, broken.price("stone").join());
        assertEquals("log.failed", this.entries.getFirst().type());
    }

    @Test
    void whatIsTooLongIsCutBetweenTwoSigns() {
        this.log.record(LogDraft.activity("item.named").with("name", "a".repeat(499) + "\uD83D\uDE00").with("none", null).with("line", "a\nb"));
        assertEquals("a".repeat(499), this.entries.getFirst().attributes().get("name"));
        assertEquals("a b", this.entries.getFirst().attributes().get("line"));
        assertFalse(this.entries.getFirst().attributes().containsKey("none"));
        assertThrows(IllegalArgumentException.class, () -> LogDraft.activity("Item Named"));
    }

    @Test
    void warningsOfTheConsoleAreRecordedWithoutAddresses() {
        LoggerEntries console = new LoggerEntries(this.log);
        console.publish(new LogRecord(Level.INFO, "Started."));
        console.publish(new LogRecord(Level.WARNING, "No answer from https://shop.example/api?key=1 at 10.0.0.1:3306."));
        console.publish(new LogRecord(Level.SEVERE, "Lost."));
        assertEquals("No answer from (address) at (address).", this.entries.getFirst().attributes().get("message"));
        assertEquals(LogSeverity.ERROR, this.entries.getLast().severity());
        assertEquals(2, this.entries.size());
    }
}
