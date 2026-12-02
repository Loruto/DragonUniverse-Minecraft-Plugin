package com.kodari.dragonuniverse.character;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.world.Adventures;
import org.bukkit.GameMode;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class LifeSystemTest {
    @Test public void actualDeathRespectsDuelExemptionAndLocksCommands(){
        var plugin=mock(DragonUniversePlugin.class);
        var adventures=mock(Adventures.class);
        var player=mock(Player.class);
        var profile=new Profile();profile.race=Profile.Race.HUMAN;profile.characterName="Warrior";profile.trait="swift";
        var config=new YamlConfiguration();config.set("lives.mode","permadeath");
        when(plugin.profile(player)).thenReturn(profile);when(plugin.getConfig()).thenReturn(config);
        when(plugin.adventures()).thenReturn(adventures);when(player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        var event=mock(PlayerDeathEvent.class);when(event.getEntity()).thenReturn(player);
        var system=new LifeSystem(plugin);
        when(adventures.inDuel(player)).thenReturn(true);
        system.death(event);assertEquals(0,profile.livesLost);
        when(adventures.inDuel(player)).thenReturn(false);
        system.death(event);assertTrue(system.eliminated(player));verify(plugin,times(1)).saveProfile(player);
        assertFalse(system.allowed(player,"fusion"));assertFalse(system.allowed(player,"transform"));assertTrue(system.allowed(player,"lives"));
        var change=new PlayerGameModeChangeEvent(player,GameMode.SURVIVAL);
        system.modeChange(change);assertTrue(change.isCancelled());
        var spectator=new PlayerGameModeChangeEvent(player,GameMode.SPECTATOR);
        system.modeChange(spectator);assertFalse(spectator.isCancelled());
        config.set("lives.mode","off");assertTrue(system.allowed(player,"transform"));
        assertEquals(1,profile.livesLost);
    }
}
