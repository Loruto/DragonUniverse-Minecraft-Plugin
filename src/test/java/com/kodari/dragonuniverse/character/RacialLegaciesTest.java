package com.kodari.dragonuniverse.character;

import com.kodari.dragonuniverse.data.ProfileStore;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;
import static com.kodari.dragonuniverse.character.Profile.Race.*;

public class RacialLegaciesTest {
    @Rule public TemporaryFolder folder=new TemporaryFolder();
    private Profile ready(Profile.Race race){
        var p=new Profile();p.race=race;p.characterName="Warrior";p.trait="swift";
        p.xp=(int)Stats.threshold(30);p.trainingPoints=100;
        RaceProgression.setRank(p,3);p.specialTraining.put("meditation",9);p.campaignStage=6;
        return p;
    }
    @Test public void namekianRequiresMentorAndSequentialClaims(){
        var p=ready(NAMEKIAN);
        assertFalse(RacialLegacies.claim(p,NAMEKIAN,1,false));
        assertFalse(RacialLegacies.claim(p,NAMEKIAN,2,true));
        for(int i=1;i<=3;i++){
            assertTrue(RacialLegacies.claim(p,NAMEKIAN,i,true));
            assertFalse(RacialLegacies.claim(p,NAMEKIAN,i,true));
        }
        assertEquals(20,p.trainingPoints);assertEquals(6,Stats.healthBonus(p),0);
        assertEquals(1.15,Stats.energy(p),1e-8);
        assertFalse(RacialLegacies.claim(p,NAMEKIAN,4,true));
    }
    @Test public void majinRequiresOwnCampaignProgress(){
        var p=ready(MAJIN);p.campaignStage=3;
        assertFalse(RacialLegacies.claim(p,MAJIN,1,false));
        p.campaignStage=4;assertTrue(RacialLegacies.claim(p,MAJIN,1,false));
        assertFalse(RacialLegacies.claim(p,MAJIN,2,false));
        p.campaignStage=5;assertTrue(RacialLegacies.claim(p,MAJIN,2,false));
        p.campaignStage=6;assertTrue(RacialLegacies.claim(p,MAJIN,3,false));
        assertEquals(1.06,Stats.energy(p),1e-8);
        assertEquals(1.06,Stats.melee(p),1e-8);
        assertEquals(.94,Stats.incoming(p),1e-8);assertEquals(20,p.trainingPoints);
    }
    @Test public void noWrongRaceStaleOrTransformedClaims(){
        var p=ready(NAMEKIAN);p.specialTraining.put("meditation",2);
        assertFalse(RacialLegacies.claim(p,NAMEKIAN,1,true));
        p.specialTraining.put("meditation",9);p.form="orange_namekian";
        assertFalse(RacialLegacies.claim(p,NAMEKIAN,1,true));
        p.form="base";p.kaioken=1;assertFalse(RacialLegacies.claim(p,NAMEKIAN,1,true));
        p.kaioken=0;assertFalse(RacialLegacies.claim(p,MAJIN,1,true));
        p.trainingPoints=14;assertFalse(RacialLegacies.claim(p,NAMEKIAN,1,true));
        p.trainingPoints=100;RaceProgression.setRank(p,1);assertFalse(RacialLegacies.claim(p,NAMEKIAN,1,true));
        RaceProgression.setRank(p,2);p.xp=0;assertFalse(RacialLegacies.claim(p,NAMEKIAN,1,true));
    }
    @Test public void fusionSuspendsBenefitsAndAdminCannotExceedCap(){
        var p=ready(NAMEKIAN);assertTrue(RacialLegacies.setCount(p,3));
        assertFalse(RacialLegacies.setCount(p,4));assertFalse(RacialLegacies.setCount(p,-1));
        p.fusionPartner=new java.util.EnumMap<>(Profile.Stat.class);
        assertEquals(0,RacialLegacies.health(p),0);assertEquals(1,RacialLegacies.energy(p),0);
        assertFalse(RacialLegacies.setCount(p,2));
        p.fusionPartner=null;p.race=MAJIN;assertEquals(0,RacialLegacies.count(p));
        p.race=ANDROID;assertFalse(RacialLegacies.setCount(p,1));assertTrue(p.infiniteKi());
    }
    @Test public void legacyDataSurvivesReloadWithoutRepeatingClaims() throws Exception {
        var dir=folder.newFolder();var id=java.util.UUID.randomUUID();
        var store=new ProfileStore(dir);var p=store.get(id);p.race=NAMEKIAN;p.trainingPoints=50;
        assertEquals(0,RacialLegacies.count(p));
        assertTrue(RacialLegacies.setCount(p,2));p.majinEssences=1;store.save(id);
        var loaded=new ProfileStore(dir).get(id);
        assertEquals(2,RacialLegacies.count(loaded));assertEquals(50,loaded.trainingPoints);
        assertFalse(RacialLegacies.claim(loaded,NAMEKIAN,2,true));
        loaded.race=MAJIN;assertEquals(1,RacialLegacies.count(loaded));
    }
}
