package com.kodari.dragonuniverse.rpg;

import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.combat.TechniqueProgression;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class MasterLessonsTest {
 private Profile ready(){var p=new Profile();p.race=Profile.Race.HUMAN;p.characterName="Warrior";p.trait="swift";p.xp=(int)Stats.threshold(30);p.trainingPoints=100;return p;}
 @Test public void specialistSchoolsCoverEveryTechniqueExactlyOnce(){
  Map<String,Integer> counts=new HashMap<>();
  for(var s:MasterLessons.School.values())if(s!=MasterLessons.School.GENERAL)for(String id:s.syllabus())counts.merge(id,1,Integer::sum);
  assertEquals(TechniqueProgression.ALL.keySet(),counts.keySet());assertTrue(counts.values().stream().allMatch(n->n==1));
  assertEquals(TechniqueProgression.ALL.size(),MasterLessons.School.GENERAL.syllabus().size());
 }
 @Test public void appropriateTeacherGrantsOnceAndChargesExactCost(){
  var p=ready();var school=MasterLessons.School.SAIYAN;
  assertEquals(36,MasterLessons.cost(MasterLessons.School.GENERAL,"finalflash"));
  assertEquals(27,MasterLessons.cost(school,"finalflash"));
  assertEquals(MasterLessons.Result.LEARNED,MasterLessons.learn(p,school,"finalflash"));
  assertEquals(73,p.trainingPoints);assertTrue(TechniqueProgression.unlocked(p,"finalflash"));
  assertEquals(MasterLessons.Result.ALREADY_KNOWN,MasterLessons.learn(p,school,"finalflash"));assertEquals(73,p.trainingPoints);
 }
 @Test public void wrongTeacherIncompleteCharacterAndInsufficientProgressDoNotSpend(){
  var p=ready();
  assertEquals(MasterLessons.Result.WRONG_SCHOOL,MasterLessons.learn(p,MasterLessons.School.TURTLE,"finalflash"));
  p.xp=0;assertEquals(MasterLessons.Result.LEVEL_REQUIRED,MasterLessons.learn(p,MasterLessons.School.SAIYAN,"finalflash"));
  p.xp=(int)Stats.threshold(30);p.trainingPoints=1;assertEquals(MasterLessons.Result.INSUFFICIENT_POINTS,MasterLessons.learn(p,MasterLessons.School.SAIYAN,"finalflash"));
  p.characterName="";assertEquals(MasterLessons.Result.INCOMPLETE_CHARACTER,MasterLessons.learn(p,MasterLessons.School.SAIYAN,"finalflash"));
  assertEquals(1,p.trainingPoints);assertTrue(p.grantedTechniques.isEmpty());
 }
 @Test public void generalistCompatibilityAndNormalUnlockRemain(){
  var p=ready();p.techniqueMastery.put("kiblast",5);
  assertEquals(MasterLessons.Result.ALREADY_KNOWN,MasterLessons.learn(p,MasterLessons.School.GENERAL,"kamehameha"));
  assertEquals(MasterLessons.Result.LEARNED,MasterLessons.learn(p,MasterLessons.School.GENERAL,"godbreaker"));
  assertEquals(31,p.trainingPoints);assertNull(MasterLessons.School.parse("unknown"));assertEquals(MasterLessons.School.TURTLE,MasterLessons.School.parse("TURTLE"));
 }
}
