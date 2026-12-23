package io.github.mcengine.mclibs.common.discord;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Checks that every queued message completes: sent, dropped or closed.
 */
@Timeout(10)
class QueuedDiscordApiTest {

    /**
     * What was delivered, in order.
     */
    private final List<String> delivered = new CopyOnWriteArrayList<>();

    /**
     * Opens when the sending thread took its first message.
     */
    private final CountDownLatch busy = new CountDownLatch(1);

    /**
     * Holds the sending thread until opened.
     */
    private final CountDownLatch gate = new CountDownLatch(1);

    private QueuedDiscordApi queue(int capacity) {
        Logger logger = Logger.getAnonymousLogger();
        logger.setLevel(Level.OFF);
        return new QueuedDiscordApi(capacity, message -> {
            this.busy.countDown();
            try {
                this.gate.await();
            } catch (InterruptedException e) {
                return DiscordSendResult.dropped("closed");
            }
            if (message.content().equals("boom")) {
                throw new IllegalStateException("boom");
            }
            this.delivered.add(message.content());
            return DiscordSendResult.sent(204);
        }, () -> { }, logger);
    }

    @Test
    void deliversInOrder() {
        try (QueuedDiscordApi queue = queue(8)) {
            this.gate.countDown();
            List<CompletableFuture<DiscordSendResult>> sent = new ArrayList<>();
            for (String text : List.of("a", "b", "c")) {
                sent.add(queue.sendMessage(text));
            }
            sent.forEach(CompletableFuture::join);
        }
        assertEquals(List.of("a", "b", "c"), this.delivered);
    }

    @Test
    void aFullQueueDropsTheOldestAndCompletesIt() throws InterruptedException {
        try (QueuedDiscordApi queue = queue(2)) {
            queue.sendMessage("running");
            this.busy.await();
            CompletableFuture<DiscordSendResult> oldest = queue.sendMessage("oldest");
            queue.sendMessage("middle");
            CompletableFuture<DiscordSendResult> newest = queue.sendMessage("newest");

            assertEquals(DiscordSendResult.Status.DROPPED, oldest.join().status());
            assertEquals(1, queue.droppedCount());
            this.gate.countDown();
            newest.join();
        }
        assertEquals(List.of("running", "middle", "newest"), this.delivered);
    }

    @Test
    void closingCompletesEveryMessage() throws InterruptedException {
        QueuedDiscordApi queue = queue(4);
        CompletableFuture<DiscordSendResult> running = queue.sendMessage("running");
        this.busy.await();
        CompletableFuture<DiscordSendResult> waiting = queue.sendMessage("waiting");

        queue.close();
        queue.close();

        assertEquals(DiscordSendResult.Status.DROPPED, running.join().status());
        assertEquals(DiscordSendResult.Status.DROPPED, waiting.join().status());
        assertThrows(IllegalStateException.class, () -> queue.sendMessage("late"));
    }

    @Test
    void aBrokenDeliveryFailsOneMessageOnly() {
        try (QueuedDiscordApi queue = queue(4)) {
            this.gate.countDown();
            assertEquals(DiscordSendResult.Status.FAILED, queue.sendMessage("boom").join().status());
            assertEquals(DiscordSendResult.Status.SENT, queue.sendMessage("next").join().status());
        }
    }
}
