package io.github.mcengine.mclibs.bukkit.log;

import io.github.mcengine.mclibs.api.log.LogActor;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.entity.Player;

/** Says who uses a command. */
final class Senders {

    private Senders() {
    }

    static LogActor actor(CommandSender sender) {
        return switch (sender) {
            case Player player -> LogActor.player(player.getUniqueId(), player.getName());
            case ConsoleCommandSender console -> LogActor.CONSOLE;
            case RemoteConsoleCommandSender remote -> new LogActor("rcon", null, null);
            case BlockCommandSender block -> new LogActor("command_block", null, null);
            default -> LogActor.SERVER;
        };
    }
}
