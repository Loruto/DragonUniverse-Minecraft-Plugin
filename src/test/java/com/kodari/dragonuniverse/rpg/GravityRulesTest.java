package com.kodari.dragonuniverse.rpg;
import org.junit.Test;
import static org.junit.Assert.*;
public class GravityRulesTest {
 @Test public void intensityAliasesPreserveOldCommands(){
  assertEquals(1,GravityRules.parse("1"));assertEquals(1,GravityRules.parse("2g"));
  assertEquals(2,GravityRules.parse("2"));assertEquals(2,GravityRules.parse("5G"));
  assertEquals(3,GravityRules.parse("3"));assertEquals(3,GravityRules.parse("10g"));
  assertEquals(0,GravityRules.parse("100g"));assertNull(GravityRules.intensity(0));
 }
 @Test public void movementPressureIncreasesWithoutChangingTrainingRewards(){
  double movement=1,jump=1;
  for(int tier=1;tier<=3;tier++){var i=GravityRules.intensity(tier);assertTrue(i.movement()<movement);assertTrue(i.jump()<jump);movement=i.movement();jump=i.jump();assertTrue(TrainingRules.objective("gravity",TrainingRules.tier(tier)).startsWith(i.g()+"g"));}
  assertEquals(8,TrainingRules.tier(3).tp());assertEquals(120,TrainingRules.tier(3).xp());
 }
 @Test public void radiusAndMaximumAreBounded(){
  assertEquals(4,GravityRules.radius(-1));assertEquals(32,GravityRules.radius(999));
  assertTrue(GravityRules.inside(64,8));assertFalse(GravityRules.inside(64.01,8));assertFalse(GravityRules.inside(Double.NaN,8));
  assertTrue(GravityRules.allowed(2,2));assertFalse(GravityRules.allowed(3,2));assertFalse(GravityRules.allowed(0,3));assertTrue(GravityRules.allowed(1,-5));
 }
}
