package com.kodari.dragonuniverse.character;
import com.kodari.dragonuniverse.data.ProfileStore;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;
import static com.kodari.dragonuniverse.character.LifeRules.Mode.*;

public class LifeRulesTest {
 @Rule public TemporaryFolder folder=new TemporaryFolder();
 private Profile ready(){var p=new Profile();p.race=Profile.Race.HUMAN;p.characterName="Warrior";p.trait="swift";return p;}
 @Test public void disabledAndExemptDeathsDoNotConsumeLives(){
  var p=ready();assertFalse(LifeRules.recordDeath(p,OFF,3,true,false));
  assertFalse(LifeRules.recordDeath(p,LIVES,3,true,true));assertFalse(LifeRules.recordDeath(p,LIVES,3,false,false));
  assertFalse(LifeRules.recordDeath(new Profile(),PERMADEATH,3,true,false));assertEquals(0,p.livesLost);
 }
 @Test public void threeLivesExhaustExactlyOnce(){
  var p=ready();for(int i=1;i<=3;i++){assertTrue(LifeRules.recordDeath(p,LIVES,3,true,false));assertEquals(3-i,LifeRules.remaining(p,LIVES,3));}
  assertTrue(LifeRules.eliminated(p,LIVES,3));assertFalse(LifeRules.recordDeath(p,LIVES,3,true,false));
  assertEquals(3,p.livesLost);
 }
 @Test public void oneLifeModeAndConfigurationChangesRetainHistory(){
  var p=ready();assertTrue(LifeRules.recordDeath(p,PERMADEATH,100,true,false));assertTrue(LifeRules.eliminated(p,PERMADEATH,100));
  assertFalse(LifeRules.eliminated(p,OFF,1));assertFalse(LifeRules.eliminated(p,LIVES,3));assertEquals(2,LifeRules.remaining(p,LIVES,3));
  assertTrue(LifeRules.eliminated(p,PERMADEATH,3));assertEquals(1,p.livesLost);
  assertEquals(100,LifeRules.limit(LIVES,1000));assertEquals(1,LifeRules.limit(LIVES,-1));assertEquals(OFF,LifeRules.mode("bad"));
 }
 @Test public void staffReviveDoesNotResetCharacter(){
  var p=ready();p.xp=500;p.mastery.put("base",90);
  assertTrue(LifeRules.setRemaining(p,LIVES,3,0));assertTrue(LifeRules.eliminated(p,LIVES,3));
  assertFalse(LifeRules.setRemaining(p,LIVES,3,4));assertFalse(LifeRules.setRemaining(p,OFF,3,1));
  assertTrue(LifeRules.revive(p));assertEquals(3,LifeRules.remaining(p,LIVES,3));assertEquals(500,p.xp);assertEquals(90,(int)p.mastery.get("base"));
 }
 @Test public void deathAndSpectatorOwnershipSurviveReload() throws Exception{
  var dir=folder.newFolder();var id=java.util.UUID.randomUUID();var store=new ProfileStore(dir);var p=store.get(id);
  p.race=Profile.Race.HUMAN;p.characterName="Warrior";p.trait="swift";assertEquals(0,p.livesLost);
  LifeRules.recordDeath(p,PERMADEATH,3,true,false);p.livesSpectator=true;store.save(id);
  var loaded=new ProfileStore(dir).get(id);assertTrue(loaded.livesSpectator);assertTrue(LifeRules.eliminated(loaded,PERMADEATH,3));assertEquals("Warrior",loaded.characterName);
 }
}
