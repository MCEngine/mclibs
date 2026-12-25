package io.github.mcengine.mclibs.bukkit.world;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdleWorldsTest {

    private static final long MINUTE = Duration.ofMinutes(1).toNanos();

    private final World world = mock(World.class);
    private final World main = mock(World.class);
    private final List<World> unloaded = new ArrayList<>();
    private final PlatformScheduler scheduler = mock(PlatformScheduler.class);
    private final IdleWorlds idle = new IdleWorlds(scheduler, Duration.ofMinutes(5), found -> found != main, unloaded::add);

    @Test
    void unloadsAfterFiveEmptyMinutesAndAPlayerStartsThemAgain() {
        when(world.getUID()).thenReturn(UUID.randomUUID());
        when(main.getUID()).thenReturn(UUID.randomUUID());
        try (MockedStatic<Bukkit> server = mockStatic(Bukkit.class)) {
            server.when(Bukkit::getWorlds).thenReturn(List.of(main, world));
            idle.check(0);
            idle.check(4 * MINUTE);
            when(world.getPlayers()).thenReturn(List.of(mock(Player.class)));
            idle.check(5 * MINUTE);
            when(world.getPlayers()).thenReturn(List.of());
            idle.check(6 * MINUTE);
            idle.check(10 * MINUTE);
            assertEquals(List.of(), unloaded);
            idle.check(11 * MINUTE);
            assertEquals(List.of(world), unloaded);
            idle.check(12 * MINUTE);
            assertEquals(1, unloaded.size());
            idle.check(16 * MINUTE);
            assertEquals(2, unloaded.size());
        }
    }

    @Test
    void zeroAndFoliaNeverStart() {
        new IdleWorlds(scheduler, Duration.ZERO, found -> true, unloaded::add).start();
        when(scheduler.isRegionized()).thenReturn(true);
        idle.start();
        verify(scheduler, never()).runGlobalTimer(any(), anyLong(), anyLong());
    }
}
