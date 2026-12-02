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
 }
 @Test public void archiveIsPersistentAndLatestCannotBeReplayed()throws Exception{
  var root=folder.newFolder().toPath();var id=UUID.randomUUID();
  var a=new PdArchive(root);String first=PdArchive.id(1),second=PdArchive.id(2);
  var f=a.path(id,first,false);java.nio.file.Files.createDirectories(f.getParent());java.nio.file.Files.writeString(f,"first");
  var s=a.path(id,second,false);java.nio.file.Files.writeString(s,"second");
  assertEquals(second,new PdArchive(root).latest(id).orElseThrow().id());
  a.consume(id,second);a.consume(id,second);
  var latest=new PdArchive(root).latest(id).orElseThrow();assertTrue(latest.consumed());assertEquals(second,latest.id());
  assertTrue(java.nio.file.Files.exists(f));assertFalse(java.nio.file.Files.exists(s));
 }

 @Test public void offlineVoidSurvivesRestartAndReplacesNewCharacter()throws Exception{
  var root=folder.newFolder();var id=UUID.randomUUID();var store=new ProfileStore(root);
  var old=new Profile();old.race=Profile.Race.SAIYAN;old.characterName="Old";old.trait="swift";old.surname="Vegeta";old.surnameRarity="LEGENDARY";old.xp=12345;old.mastery.put("base",90);
  store.replace(id,old);
  var archive=new PdArchive(root.toPath().resolve("pd-archives"));String key=PdArchive.id(100);
  var snapshot=new YamlConfiguration();snapshot.set("archive-id",key);snapshot.set("profile",store.snapshot(id));snapshot.set("character-name",old.fullName());snapshot.set("time",100L);
  snapshot.set("inventory",java.util.Arrays.asList(new org.bukkit.inventory.ItemStack[41]));snapshot.set("ender",java.util.Arrays.asList(new org.bukkit.inventory.ItemStack[27]));
  snapshot.set("level",12);snapshot.set("total-exp",216);snapshot.set("exp",.5);
  var path=archive.path(id,key,false);java.nio.file.Files.createDirectories(path.getParent());snapshot.save(path.toFile());
  var fresh=new Profile();fresh.race=Profile.Race.HUMAN;fresh.characterName="New";fresh.trait="swift";fresh.xp=50;store.replace(id,fresh);
  var plugin=mock(DragonUniversePlugin.class);when(plugin.getLogger()).thenReturn(java.util.logging.Logger.getLogger("PD-test"));when(plugin.getDataFolder()).thenReturn(root);when(plugin.getConfig()).thenReturn(new YamlConfiguration());
  var fusion=mock(com.kodari.dragonuniverse.fusion.Fusions.class);when(plugin.fusions()).thenReturn(fusion);
  try(var bukkit=mockStatic(org.bukkit.Bukkit.class)){
   bukkit.when(()->org.bukkit.Bukkit.getPlayer(id)).thenReturn(null);
   var system=new LifeSystem(plugin,store);
   assertEquals(LifeSystem.VoidResult.QUEUED,system.voidDeath(id,"Moderator","Unfair death"));
   assertEquals("New",store.get(id).characterName); // offline state isn't mutated until login
   assertEquals(LifeSystem.VoidResult.NONE,system.voidDeath(id,"Moderator","Duplicate request"));
   var reloadedStore=new ProfileStore(root);var restarted=new LifeSystem(plugin,reloadedStore);
   var player=mock(Player.class);when(player.getUniqueId()).thenReturn(id);when(player.isOnline()).thenReturn(true);when(player.getGameMode()).thenReturn(GameMode.SURVIVAL);
   var inventory=mock(org.bukkit.inventory.PlayerInventory.class);var ender=mock(org.bukkit.inventory.Inventory.class);
   when(player.getInventory()).thenReturn(inventory);when(inventory.getSize()).thenReturn(41);
   when(player.getEnderChest()).thenReturn(ender);when(ender.getSize()).thenReturn(27);
   when(player.getActivePotionEffects()).thenReturn(java.util.List.of());when(player.getMaxHealth()).thenReturn(20d);
   assertTrue(restarted.eliminated(player));restarted.reconcile(player);
   assertFalse(restarted.eliminated(player));assertEquals("Old",reloadedStore.get(id).characterName);
   assertEquals("Vegeta",reloadedStore.get(id).surname);assertEquals(12345,reloadedStore.get(id).xp);assertEquals(90,(int)reloadedStore.get(id).mastery.get("base"));
   verify(inventory).clear();verify(ender).clear();verify(inventory).setContents(any(org.bukkit.inventory.ItemStack[].class));verify(ender).setContents(any(org.bukkit.inventory.ItemStack[].class));
   verify(player).setLevel(12);verify(player).setTotalExperience(216);
   assertTrue(archive.latest(id).orElseThrow().consumed());
   assertEquals(LifeSystem.VoidResult.NONE,restarted.voidDeath(id,"Moderator","Replay"));
  }
 }
}
