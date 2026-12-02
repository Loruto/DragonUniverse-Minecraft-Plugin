package com.kodari.dragonuniverse.character;
import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.data.ProfileStore;
import org.bukkit.GameMode;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import java.util.UUID;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class LifeSystemTest {
 @Rule public TemporaryFolder folder=new TemporaryFolder();
 @Test public void pendingJournalLocksEvenWhenPdIsOff()throws Exception{
  var root=folder.newFolder();var id=UUID.randomUUID();var pending=new java.io.File(root,"pending-pd");assertTrue(pending.mkdir());assertTrue(new java.io.File(pending,id+".yml").createNewFile());
  var plugin=mock(DragonUniversePlugin.class);var config=new YamlConfiguration();when(plugin.getDataFolder()).thenReturn(root);when(plugin.getConfig()).thenReturn(config);
  var player=mock(Player.class);when(player.getUniqueId()).thenReturn(id);
  var system=new LifeSystem(plugin,new ProfileStore(root));
  assertEquals(LifeRules.Mode.OFF,system.mode());assertTrue(system.eliminated(player));assertFalse(system.allowed(player,"fusion"));assertTrue(system.allowed(player,"pd"));
  var change=new PlayerGameModeChangeEvent(player,GameMode.SURVIVAL);system.modeChange(change);assertTrue(change.isCancelled());
  assertFalse(system.fresh(player));assertFalse(system.voidDeath(player));
 }
}
