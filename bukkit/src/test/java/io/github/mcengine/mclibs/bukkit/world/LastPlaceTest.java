package io.github.mcengine.mclibs.bukkit.world;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LastPlaceTest {

    private final Player player = mock(Player.class);
    private final World world = mock(World.class);
    private final PersistentDataContainer data = mock(PersistentDataContainer.class);

    @Test
    void thePlaceComesBackOnlyWhileTheWorldIsNotLoaded() {
        when(world.getName()).thenReturn("realm/a/main/odd;name");
        when(player.getWorld()).thenReturn(world);
        when(player.getLocation()).thenReturn(new Location(world, -1.5, 64, 2.25, 90f, -10f));
        when(player.getPersistentDataContainer()).thenReturn(data);
        LastPlace.remember(player);
        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        verify(data).set(any(), eq(PersistentDataType.STRING), text.capture());
        when(data.get(any(), eq(PersistentDataType.STRING))).thenReturn(text.getValue());

        try (MockedStatic<Bukkit> server = mockStatic(Bukkit.class)) {
            LastPlace place = LastPlace.missed(player).orElseThrow();
            assertEquals("realm/a/main/odd;name", place.worldName());
            assertEquals(new Location(world, -1.5, 64, 2.25, 90f, -10f), place.at(world));
            server.when(() -> Bukkit.getWorld("realm/a/main/odd;name")).thenReturn(world);
            assertEquals(Optional.empty(), LastPlace.missed(player));
        }
    }

    @Test
    void brokenTextIsNoPlace() {
        when(player.getPersistentDataContainer()).thenReturn(data);
        when(data.get(any(), eq(PersistentDataType.STRING))).thenReturn("1;2;x;4;5;world", "1;2");
        try (MockedStatic<Bukkit> server = mockStatic(Bukkit.class)) {
            assertEquals(Optional.empty(), LastPlace.missed(player));
            assertEquals(Optional.empty(), LastPlace.missed(player));
        }
    }
}
