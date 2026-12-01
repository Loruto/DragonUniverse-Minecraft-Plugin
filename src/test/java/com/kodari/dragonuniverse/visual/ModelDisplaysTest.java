package com.kodari.dragonuniverse.visual;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.Test;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class ModelDisplaysTest {
    private final DragonUniversePlugin plugin = mock(DragonUniversePlugin.class);
    private final World world = mock(World.class);
    private final YamlConfiguration config = new YamlConfiguration();
    private final Location head = new Location(world, 0, 64, 0);

    private Player player(double x, boolean pack) {
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getLocation()).thenReturn(new Location(world, x, 64, 0));
        when(plugin.hasPack(player)).thenReturn(pack);
        return player;
    }

    @Test public void selfAndEligibleObserversAreSelected() {
        when(plugin.getConfig()).thenReturn(config);
        Player owner = player(0, true), nearby = player(48, true);
        Player hidden = player(4, true), noPack = player(4, false), distant = player(49, true);
        when(nearby.canSee(owner)).thenReturn(true);
        when(noPack.canSee(owner)).thenReturn(true);
        when(distant.canSee(owner)).thenReturn(true);
        when(world.getPlayers()).thenReturn(List.of(owner, nearby, hidden, noPack, distant));
        assertEquals(Set.of(owner.getUniqueId(), nearby.getUniqueId()),
                ModelDisplays.eligibleViewers(plugin, head, owner));
        verify(owner, never()).canSee(owner);
        config.set("visual.self-cosmetics", false);
        assertEquals(Set.of(nearby.getUniqueId()), ModelDisplays.eligibleViewers(plugin, head, owner));
    }

    @Test public void ownerWithoutPackCanStillBeSeenByPackedObservers() {
        when(plugin.getConfig()).thenReturn(config);
        Player owner = player(0, false), observer = player(3, true);
        when(observer.canSee(owner)).thenReturn(true);
        when(world.getPlayers()).thenReturn(List.of(owner, observer));
        assertEquals(Set.of(observer.getUniqueId()), ModelDisplays.eligibleViewers(plugin, head, owner));
        when(plugin.hasPack(observer)).thenReturn(false);
        assertTrue(ModelDisplays.eligibleViewers(plugin, head, owner).isEmpty());
    }

    @Test public void sceneDoesNotDependOnSelfCosmetics() {
        when(plugin.getConfig()).thenReturn(config);
        config.set("visual.self-cosmetics", false);
        Player viewer = player(0, true);
        when(world.getPlayers()).thenReturn(List.of(viewer));
        assertEquals(Set.of(viewer.getUniqueId()), ModelDisplays.eligibleViewers(plugin, head, null));
    }

    @Test public void yawWrapDoesNotCauseUnnecessaryTeleport() {
        assertEquals(2.0, ModelDisplays.angleDistance(179, -179), 0.0001);
        assertEquals(0.0, ModelDisplays.angleDistance(360, 0), 0.0001);
        assertEquals(90.0, ModelDisplays.angleDistance(45, -45), 0.0001);
    }
}
