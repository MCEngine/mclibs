package io.github.mcengine.mclibs.bukkit.settings;

import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.log.LogContext;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerCommandEvent;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Asks a person for a secret, such as a key or a password, and takes their next line as the answer.
 * The line reaches no other player, no log and no AI.
 */
public final class SecretQuestion implements Listener {

    /** The one that listens. */
    public static final SecretQuestion INSTANCE = new SecretQuestion();

    /** Less than an AI worker may take, so the AI hears that nobody answered. */
    private static final int SECONDS = 90;
    private static final String HIDDEN = "(hidden)";

    private final Map<UUID, CompletableFuture<Optional<String>>> waiting = new ConcurrentHashMap<>();

    private SecretQuestion() {
    }

    /**
     * Asks a player or the console.
     *
     * @param caller Who to ask.
     * @param what   What to type, for the person, such as {@code the token of MCPackage}.
     * @return A future holding the answer; empty when they typed {@code cancel}, left, or did not
     *         answer in 90 seconds. It fails when nobody is there or a question is still open.
     */
    public CompletableFuture<Optional<String>> ask(ToolCaller caller, String what) {
        CommandSender person = person(caller);
        if (person == null) {
            return CompletableFuture.failedFuture(new IllegalStateException("Nobody is there to type it."));
        }
        UUID id = UUID.fromString(caller.accountUuid());
        CompletableFuture<Optional<String>> answer = new CompletableFuture<>();
        if (this.waiting.putIfAbsent(id, answer) != null) {
            return CompletableFuture.failedFuture(new IllegalStateException("This person was already asked for something else."));
        }
        person.sendMessage(ChatColor.YELLOW + "Type " + ChatColor.WHITE + what + ChatColor.YELLOW + ". Your next message"
                + " is taken as the answer. No other player and no AI sees it. Type 'cancel' to stop.");
        // The answer comes on the thread of the chat, and what it changes is still done by whoever was asked.
        LogContext context = LogContext.current();
        CompletableFuture<Optional<String>> told = new CompletableFuture<>();
        answer.completeOnTimeout(Optional.empty(), SECONDS, TimeUnit.SECONDS).thenAccept(text -> {
            this.waiting.remove(id, answer);
            context.run(() -> told.complete(text));
        });
        return told;
    }

    private static CommandSender person(ToolCaller caller) {
        return caller.isServer() ? Bukkit.getConsoleSender() : caller.playerUuid().map(Bukkit::getPlayer).orElse(null);
    }

    /**
     * Takes a chat line before any other plugin reads it.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        if (answer(event.getPlayer().getUniqueId(), event.getMessage())) {
            event.setCancelled(true);
            event.setMessage(HIDDEN);
        }
    }

    /**
     * Takes a console line before any other plugin reads it.
     *
     * @param event The event.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onConsole(ServerCommandEvent event) {
        if (event.getSender() instanceof ConsoleCommandSender
                && answer(UUID.fromString(ToolCaller.SERVER.accountUuid()), event.getCommand())) {
            event.setCancelled(true);
            event.setCommand(HIDDEN);
        }
    }

    /**
     * Stops waiting for a player who left.
     *
     * @param event The event.
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        CompletableFuture<Optional<String>> answer = this.waiting.remove(event.getPlayer().getUniqueId());
        if (answer != null) {
            answer.complete(Optional.empty());
        }
    }

    private boolean answer(UUID person, String line) {
        CompletableFuture<Optional<String>> answer = this.waiting.remove(person);
        if (answer == null) {
            return false;
        }
        String text = line.trim();
        // Not on this thread: what waits for the answer writes to a database.
        answer.completeAsync(() -> text.isEmpty() || text.equalsIgnoreCase("cancel") ? Optional.empty() : Optional.of(text));
        return true;
    }
}
