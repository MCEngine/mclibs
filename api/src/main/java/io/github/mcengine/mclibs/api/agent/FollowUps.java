package io.github.mcengine.mclibs.api.agent;

import java.util.ArrayList;
import java.util.List;

/**
 * Messages that a person adds to a request while the AI still works on it. The plugin that sends the
 * request offers them, and the AI provider takes them. Every method can be called from any thread.
 */
public final class FollowUps {

    private final List<String> waiting = new ArrayList<>();
    /** What the provider wants to run for each message; null while it takes none. */
    private Runnable listener;

    /**
     * Adds a message.
     *
     * @param message The message.
     * @return false when the AI takes none: it did not start yet, works without a manager or is
     *         finishing. Send the message as a request of its own after the answer.
     */
    public boolean offer(String message) {
        Runnable told;
        synchronized (this) {
            if (this.listener == null) {
                return false;
            }
            this.waiting.add(message);
            told = this.listener;
        }
        told.run();
        return true;
    }

    /**
     * Lets messages in. Only the AI provider calls it.
     *
     * @param onMessage Runs after each message, on the thread that offers it. It must not block.
     */
    public synchronized void open(Runnable onMessage) {
        this.listener = onMessage;
    }

    /**
     * Takes the messages that nobody took yet. Only the AI provider calls it.
     *
     * @return The messages, oldest first.
     */
    public synchronized List<String> take() {
        List<String> taken = List.copyOf(this.waiting);
        this.waiting.clear();
        return taken;
    }

    /**
     * Lets no more messages in, unless one still waits. Only the AI provider calls it, before it
     * writes the answer.
     *
     * @return false when a message waits, so there is more to do.
     */
    public synchronized boolean closeIfEmpty() {
        if (!this.waiting.isEmpty()) {
            return false;
        }
        this.listener = null;
        return true;
    }

    /** Lets no more messages in and drops those that wait. Only the AI provider calls it, when the request is over. */
    public synchronized void close() {
        this.listener = null;
        this.waiting.clear();
    }
}
