package com.kodari.dragonuniverse.character;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.kodari.dragonuniverse.character.Profile.Race.*;

public class RacialSkillsTest {
    private static final long NOW=100000;
    private Profile ready(Profile.Race race){
        var p=new Profile();p.race=race;p.characterName="Warrior";p.trait="swift";
        RaceProgression.setRank(p,2);return p;
    }
    @Test public void skillsRequireRankAndBaseWithoutStacking(){
        var p=ready(ANDROID);RaceProgression.setRank(p,1);
        assertFalse(RacialSkills.activate(p,20,20,NOW).success());
        RaceProgression.setRank(p,2);p.form="ultra_instinct";
        assertFalse(RacialSkills.activate(p,20,20,NOW).success());
        p.form="base";p.kaioken=1;
        assertFalse(RacialSkills.activate(p,20,20,NOW).success());
        p.kaioken=0;p.fusionPartner=new java.util.EnumMap<>(Profile.Stat.class);
        assertFalse(RacialSkills.activate(p,20,20,NOW).success());
        assertEquals(100,p.stamina,0);
    }
    @Test public void androidOverclockIsBoundedAndCostsStaminaOnly(){
        var p=ready(ANDROID);p.ki=0;
        assertTrue(RacialSkills.activate(p,20,20,NOW).success());
        assertEquals(70,p.stamina,0);assertTrue(p.infiniteKi());
        assertEquals(1.2,RacialSkills.energy(p,NOW),0);
        assertEquals(1,RacialSkills.energy(p,NOW+6000),0);
        assertFalse(RacialSkills.activate(p,20,20,NOW+6000).success());
        RacialSkills.cancel(p);assertEquals(1,RacialSkills.energy(p,NOW+1000),0);
        assertFalse(RacialSkills.activate(p,20,20,NOW+1000).success());
        assertTrue(RacialSkills.activate(p,20,20,NOW+40000).success());
    }
    @Test public void recoverySkillsDoNotExceedReservesOrSpendAtFull(){
        var human=ready(HUMAN);human.ki=95;
        assertTrue(RacialSkills.activate(human,20,20,NOW).success());
        assertEquals(100,human.ki,0);assertEquals(80,human.stamina,0);
        var namek=ready(NAMEKIAN);
        assertFalse(RacialSkills.activate(namek,20,20,NOW).success());
        var result=RacialSkills.activate(namek,18,20,NOW);
        assertTrue(result.success());assertEquals(2,result.heal(),0);assertEquals(75,namek.ki,0);
    }
    @Test public void otherThreeCombatSkillsAreDistinct(){
        var saiyan=ready(SAIYAN);assertFalse(RacialSkills.activate(saiyan,7,20,NOW).success());
        assertTrue(RacialSkills.activate(saiyan,6,20,NOW).success());
        assertEquals(1.15,RacialSkills.melee(saiyan,.3,NOW),0);
        assertEquals(1,RacialSkills.melee(saiyan,.31,NOW),0);
        var majin=ready(MAJIN);assertTrue(RacialSkills.activate(majin,20,20,NOW).success());
        assertEquals(.8,RacialSkills.incoming(majin,NOW),0);
        majin.form="majin_awakening";assertEquals(1,RacialSkills.incoming(majin,NOW),0);
        var frieza=ready(FRIEZA);assertTrue(RacialSkills.activate(frieza,20,20,NOW).success());
        assertEquals(.75,RacialSkills.kiCost(frieza,NOW),0);
        assertEquals(1,RacialSkills.kiCost(frieza,NOW+8000),0);
    }
    @Test public void cooldownSurvivesPersistenceButActiveBuffDoesNot() throws Exception{
        var dir=java.nio.file.Files.createTempDirectory("racial-skill-test");
        try {
            var id=java.util.UUID.randomUUID();var store=new com.kodari.dragonuniverse.data.ProfileStore(dir.toFile());
            var p=store.get(id);p.race=MAJIN;p.characterName="Warrior";p.trait="swift";RaceProgression.setRank(p,2);
            long now=System.currentTimeMillis();
            assertTrue(RacialSkills.activate(p,20,20,now).success());store.save(id);
            var loaded=new com.kodari.dragonuniverse.data.ProfileStore(dir.toFile()).get(id);
            assertEquals(now+40000,loaded.racialSkillReadyAt);
            assertFalse(RacialSkills.active(loaded,MAJIN,now));
            assertFalse(RacialSkills.activate(loaded,20,20,now).success());
        } finally {try(var files=java.nio.file.Files.walk(dir)){for(var file:files.sorted(java.util.Comparator.reverseOrder()).toList())java.nio.file.Files.delete(file);}}
    }
}
