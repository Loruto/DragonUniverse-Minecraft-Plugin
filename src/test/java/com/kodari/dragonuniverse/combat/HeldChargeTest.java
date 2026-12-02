package com.kodari.dragonuniverse.combat;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.fusion.Fusions;
import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;
import org.junit.Before;
import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class HeldChargeTest {
    private final DragonUniversePlugin plugin=mock(DragonUniversePlugin.class);
    private final Player player=mock(Player.class);
    private final PlayerInventory inventory=mock(PlayerInventory.class);
    private final Profile profile=new Profile();
    private final UUID id=UUID.randomUUID();
    private final World world=mock(World.class);
    private Abilities abilities;
    @Before public void setup(){
        var config=new YamlConfiguration();
        config.set("abilities.kamehameha.damage",12);
        config.set("abilities.kamehameha.range",30);
        config.set("abilities.kamehameha.cooldown",15);
        config.set("abilities.kamehameha.charge-ticks",24);
        config.set("abilities.kiblast.damage",5);
        config.set("abilities.kiblast.charge-ticks",0);
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.profile(player)).thenReturn(profile);
        when(plugin.lives()).thenReturn(mock(LifeSystem.class));
        when(plugin.fusions()).thenReturn(mock(Fusions.class));
        when(plugin.holdsTechnique(player,"kamehameha")).thenReturn(true);
        profile.race=Profile.Race.HUMAN;profile.ki=100;profile.grantedTechniques.add("kamehameha");
        when(player.getUniqueId()).thenReturn(id);when(player.isOnline()).thenReturn(true);
        when(player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(player.getInventory()).thenReturn(inventory);when(inventory.getHeldItemSlot()).thenReturn(2);
        when(player.getWorld()).thenReturn(world);when(world.getUID()).thenReturn(UUID.randomUUID());
        when(player.getEyeLocation()).thenAnswer(call->new Location(world,0,65,0));
        when(player.getLocation()).thenAnswer(call->new Location(world,0,64,0));
        abilities=new Abilities(plugin);
    }
    @Test public void heldChargeConsumesKiOnlyOnReleaseAndCannotReplay(){
        assertTrue(abilities.beginHeld(player,"kamehameha"));
        assertTrue(abilities.charging(id));assertEquals(100,profile.ki,.001);
        assertFalse(abilities.beginHeld(player,"kamehameha"));
        abilities.releaseHeld(player,"kamehameha",10);
        assertFalse(abilities.charging(id));assertTrue(profile.ki<100);
        verify(player,times(1)).playSound(any(Location.class),eq("dragonuniverse:cast"),eq(1f),eq(1f));
        double after=profile.ki;
        abilities.releaseHeld(player,"kamehameha",10);assertEquals(after,profile.ki,.001);
        assertFalse(abilities.beginHeld(player,"kamehameha"));
        verify(player,times(1)).playSound(any(Location.class),eq("dragonuniverse:cast"),eq(1f),eq(1f));
    }
    @Test public void cancelOrSwitchDoesNotFire(){
        assertTrue(abilities.beginHeld(player,"kamehameha"));
        abilities.cancelCharge(id);abilities.releaseHeld(player,"kamehameha",10);
        assertEquals(100,profile.ki,.001);
        assertTrue(abilities.beginHeld(player,"kamehameha"));
        when(inventory.getHeldItemSlot()).thenReturn(3);
        abilities.releaseHeld(player,"kamehameha",10);
        assertFalse(abilities.charging(id));assertEquals(100,profile.ki,.001);
    }
    @Test public void lostFocusAndZeroLengthReleaseAreRejected(){
        assertTrue(abilities.beginHeld(player,"kamehameha"));
        when(plugin.holdsTechnique(player,"kamehameha")).thenReturn(false);
        abilities.releaseHeld(player,"kamehameha",10);assertEquals(100,profile.ki,.001);
        when(plugin.holdsTechnique(player,"kamehameha")).thenReturn(true);
        assertTrue(abilities.beginHeld(player,"kamehameha"));
        abilities.releaseHeld(player,"kamehameha",0);assertEquals(100,profile.ki,.001);
        assertFalse(abilities.beginHeld(player,"kiblast"));
    }
}
