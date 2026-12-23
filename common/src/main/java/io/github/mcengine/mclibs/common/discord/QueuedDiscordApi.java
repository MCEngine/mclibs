package io.github.mcengine.mclibs.common.discord;

import io.github.mcengine.mclibs.common.http.JdkHttpTransport;

import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.logging.Logger;

/**
 * The bounded queue in front of Discord: one daemon thread delivers the
 * messages in order, and every message's future completes, whether it is sent,
 * dropped or still waiting at shutdown.
 */
final class QueuedDiscordApi implements DiscordApi {

    /**
     * Delivers one message; called on the sending thread only.
     */
    private final Function<DiscordMessage, DiscordSendResult> delivery;

    /**
     * Closes what the delivery uses.
     */
    private final Runnable release;

    /**
     * Where drops are reported.
     */
    private final Logger logger;

    /**
     * How many messages a full queue discarded.
     */
    private final AtomicLong dropped = new AtomicLong();

    /**
     * The sending thread and its queue.
     */
    private final ThreadPoolExecutor worker;

    /**
     * Builds the queue.
     *
     * @param capacity how many messages may wait
     * @param delivery delivers one message
     * @param release  closes what the delivery uses
     * @param logger   where drops are reported
     */
    QueuedDiscordApi(int capacity, Function<DiscordMessage, DiscordSendResult> delivery, Runnable release, Logger logger) {
        this.delivery = delivery;
        this.release = release;
        this.logger = logger;
        this.worker = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(capacity),
                task -> {
                    Thread thread = new Thread(task, "mclibs-discord");
                    thread.setDaemon(true);
                    return thread;
                }, this::makeRoom);
    }

    /**
     * Builds the queue with a delivery over HTTP.
     *
     * @param credential the credential to post with
     * @param config     timeouts, queue size and retry limits
     * @param logger     where problems are reported
     * @return the sender
     */
    static QueuedDiscordApi open(DiscordCredential credential, DiscordConfig config, Logger logger) {
        Objects.requireNonNull(logger, "logger");
        // No redirects: the webhook token is in the address.
        JdkHttpTransport transport = new JdkHttpTransport(config.connectTimeout(), config.requestTimeout(), false);
        DiscordDelivery delivery = new DiscordDelivery(new DiscordRequests(config.baseUri(), credential), config, transport, logger);
        return new QueuedDiscordApi(config.queueCapacity(), delivery::deliver, transport::close, logger);
    }

    @Override
    public CompletableFuture<DiscordSendResult> send(DiscordMessage message) {
        Pending pending = new Pending(Objects.requireNonNull(message, "message"));
        this.worker.execute(pending);
        return pending.outcome;
    }

    @Override
    public long droppedCount() {
        return this.dropped.get();
    }

    @Override
    public void close() {
        this.worker.shutdownNow().forEach(waiting -> ((Pending) waiting).drop("the sender was closed"));
        this.release.run();
    }

    /**
     * Discards the oldest waiting message so a new one fits.
     *
     * @param task     the new message
     * @param executor the full or closed worker
     */
    private void makeRoom(Runnable task, ThreadPoolExecutor executor) {
        if (executor.isShutdown()) {
            throw new IllegalStateException("this DiscordApi has been closed");
        }
        if (executor.getQueue().poll() instanceof Pending oldest) {
            this.logger.warning("Discord queue is full: dropped " + this.dropped.incrementAndGet() + " message(s) so far");
            oldest.drop("the queue was full");
        }
        executor.execute(task);
    }

    /**
     * One queued message and the future that reports on it.
     */
    private final class Pending implements Runnable {

        /**
         * The message.
         */
        private final DiscordMessage message;

        /**
         * Completes with what became of it.
         */
        private final CompletableFuture<DiscordSendResult> outcome = new CompletableFuture<>();

        private Pending(DiscordMessage message) {
            this.message = message;
        }

        @Override
        public void run() {
            DiscordSendResult result;
            try {
                result = QueuedDiscordApi.this.delivery.apply(this.message);
            } catch (RuntimeException e) {
                result = DiscordSendResult.failed(0, e.getClass().getSimpleName());
            }
            this.outcome.complete(result);
        }

        private void drop(String reason) {
            this.outcome.complete(DiscordSendResult.dropped(reason));
        }
    }
}
