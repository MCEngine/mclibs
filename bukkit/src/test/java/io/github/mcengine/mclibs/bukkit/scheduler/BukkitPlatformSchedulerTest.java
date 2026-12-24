package io.github.mcengine.mclibs.bukkit.scheduler;

import org.bukkit.Server;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BukkitPlatformSchedulerTest {

    private final Server server = mock(Server.class);
    private final Plugin plugin = mock(Plugin.class);
    private final BukkitScheduler bukkit = mock(BukkitScheduler.class);
    private final List<String> ran = new ArrayList<>();
    private PlatformScheduler scheduler;

    @BeforeEach
    void setUp() {
        when(this.plugin.getServer()).thenReturn(this.server);
        when(this.server.getScheduler()).thenReturn(this.bukkit);
        when(this.bukkit.runTask(eq(this.plugin), any(Runnable.class))).thenAnswer(call -> {
            call.<Runnable>getArgument(1).run();
            return null;
        });
        this.scheduler = PlatformSchedulers.create(this.plugin);
    }

    @Test
    void anEntityThatLeftRetiresItsTask() {
        Player online = mock(Player.class);
        Player beforeTheRejoin = mock(Player.class);
        UUID id = UUID.randomUUID();
        for (Player player : List.of(online, beforeTheRejoin)) {
            when(player.getServer()).thenReturn(this.server);
            when(player.getUniqueId()).thenReturn(id);
            when(player.isOnline()).thenReturn(true);
        }
        when(this.server.getPlayer(id)).thenReturn(online);

        run(online);
        run(beforeTheRejoin);
        run(mock(Entity.class));
        this.scheduler.runForEntity(mock(Entity.class), () -> this.ran.add("task"));

        assertEquals(List.of("task", "retired", "retired"), this.ran);
    }

    @Test
    void delaysShorterThanATickBecomeOneTick() {
        Runnable task = () -> { };
        this.scheduler.runGlobalLater(task, 0);
        verify(this.bukkit).runTaskLater(this.plugin, task, 1L);

        BukkitTask handle = mock(BukkitTask.class);
        when(this.bukkit.runTaskTimerAsynchronously(this.plugin, task, 1L, 40L)).thenReturn(handle);
        this.scheduler.runAsyncTimer(task, 0, 2000).cancel();
        verify(handle).cancel();
    }

    private void run(Entity entity) {
        this.scheduler.runForEntity(entity, () -> this.ran.add("task"), () -> this.ran.add("retired"));
    }
}
