package com.kodari.dragonuniverse.character;
import com.kodari.dragonuniverse.data.ProfileStore;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;
import java.util.*;

public class LifeRulesTest {
 @Rule public TemporaryFolder folder=new TemporaryFolder();
 private Profile ready(){var p=new Profile();p.race=Profile.Race.HUMAN;p.characterName="Warrior";p.trait="swift";return p;}
 @Test public void onlyEnabledSurvivalDeathOfCreatedCharacterWipes(){
  var p=ready();assertFalse(LifeRules.shouldWipe(p,false,true,false));assertTrue(LifeRules.shouldWipe(p,true,true,false));
  assertFalse(LifeRules.shouldWipe(p,true,false,false));assertFalse(LifeRules.shouldWipe(p,true,true,true));
  assertFalse(LifeRules.shouldWipe(new Profile(),true,true,false));
 }
 @Test public void surnameOddsAndPoolsAreExact(){
  int[] counts=new int[4];for(int i=0;i<10000;i++)counts[Surnames.rarity(i).ordinal()]++;
  assertArrayEquals(new int[]{7000,2200,700,100},counts);
  for(var race:Profile.Race.values())for(var rarity:Surnames.Rarity.values())assertFalse(Surnames.pool(race,rarity).isEmpty());
 }
 @Test public void surnameRollIsImmutableUntilNewProfile(){
  var p=ready();assertTrue(Surnames.ensure(p,new Random(42)));String name=p.surname,rarity=p.surnameRarity;
  assertFalse(Surnames.ensure(p,new Random(7)));assertEquals(name,p.surname);assertEquals(rarity,p.surnameRarity);
  assertFalse(Surnames.ensure(new Profile(),new Random(7)));
 }
 @Test public void wipeAndVoidProfileSnapshotRoundTrip()throws Exception{
  var dir=folder.newFolder();var id=UUID.randomUUID();var store=new ProfileStore(dir);var p=ready();
  p.xp=12345;p.mastery.put("base",90);p.trainingPoints=55;p.racialRanks.put(p.race,3);
  p.saiyanPath=Profile.SaiyanPath.DIVINE;p.grantedForms.add("beast");Surnames.ensure(p,new Random(42));
  String surname=p.surname,snapshot;store.replace(id,p);snapshot=store.snapshot(id);store.replace(id,new Profile());
  var fresh=new ProfileStore(dir).get(id);assertNull(fresh.race);assertEquals(0,fresh.xp);assertEquals(5,fresh.points);
  assertTrue(fresh.mastery.isEmpty());assertTrue(fresh.grantedForms.isEmpty());assertTrue(fresh.surname.isBlank());assertEquals(0,fresh.trainingPoints);
  store.restore(id,snapshot);var restored=new ProfileStore(dir).get(id);
  assertEquals(surname,restored.surname);assertEquals(12345,restored.xp);assertEquals(90,(int)restored.mastery.get("base"));
  assertEquals(55,restored.trainingPoints);assertTrue(restored.grantedForms.contains("beast"));assertEquals(Profile.SaiyanPath.DIVINE,restored.saiyanPath);
 }

 @Test public void disconnectWipesOnlyDuringActivePdAndNotOnServerShutdown(){
  var p=ready();
  assertTrue(LifeRules.shouldWipeDisconnect(p,true,true,false,false));
  assertFalse(LifeRules.shouldWipeDisconnect(p,false,true,false,false));
  assertFalse(LifeRules.shouldWipeDisconnect(p,true,true,false,true));
  assertFalse(LifeRules.shouldWipeDisconnect(p,true,true,true,false));
  assertFalse(LifeRules.shouldWipeDisconnect(p,true,false,false,false));
  assertFalse(LifeRules.shouldWipeDisconnect(new Profile(),true,true,false,false));
 }
}
