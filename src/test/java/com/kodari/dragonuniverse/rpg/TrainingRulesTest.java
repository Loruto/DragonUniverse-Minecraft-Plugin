package com.kodari.dragonuniverse.rpg;

import com.kodari.dragonuniverse.character.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class TrainingRulesTest {
    private static final long NOW=100000;
    private Profile ready(){var p=new Profile();p.race=Profile.Race.HUMAN;p.xp=(int)Stats.threshold(16);return p;}
    @Test public void allDisciplinesRequireTheirOwnMilestonesAndLevel(){
        var p=ready();
        for(String type:RpgRules.TRAINING.keySet()){
            assertTrue(TrainingRules.unlocked(p,type,TrainingRules.tier(1)));
            assertFalse(TrainingRules.unlocked(p,type,TrainingRules.tier(2)));
            p.specialTraining.put(type,3);assertTrue(TrainingRules.unlocked(p,type,TrainingRules.tier(2)));
            assertFalse(TrainingRules.unlocked(p,type,TrainingRules.tier(3)));
            p.specialTraining.put(type,6);assertTrue(TrainingRules.unlocked(p,type,TrainingRules.tier(3)));
        }
        p.xp=0;assertFalse(TrainingRules.unlocked(p,"flight",TrainingRules.tier(3)));
        assertNull(TrainingRules.tier(0));assertNull(TrainingRules.tier(4));
    }
    @Test public void firstTenSessionsGrantStatsThenRemainRepeatable(){
        var p=ready();var tier=TrainingRules.tier(1);
        for(int i=0;i<10;i++){
            var reward=TrainingRules.complete(p,"meditation",tier,NOW+i*60000L);
            assertNotNull(reward);assertTrue(reward.attributeGained());assertEquals(i+1,reward.milestones());
        }
        assertEquals(11,p.stat(Profile.Stat.KI_CONTROL));
        var repeat=TrainingRules.complete(p,"meditation",TrainingRules.tier(3),NOW+600000L);
        assertNotNull(repeat);assertFalse(repeat.attributeGained());assertEquals(10,repeat.milestones());
        assertEquals(8,repeat.tp());assertEquals(120,repeat.xp());assertEquals(11,p.stat(Profile.Stat.KI_CONTROL));
    }
    @Test public void cooldownAndBaseRequirementsPreventDuplicateRewards(){
        var p=ready();var tier=TrainingRules.tier(1);
        assertNotNull(TrainingRules.complete(p,"gravity",tier,NOW));
        assertNull(TrainingRules.complete(p,"flight",tier,NOW+59999));assertEquals(1,TrainingRules.recovery(p,NOW+59999));
        assertNull(TrainingRules.complete(p,"gravity",tier,NOW));
        p.kaioken=1;assertNull(TrainingRules.complete(p,"gravity",tier,NOW+60000));p.kaioken=0;
        p.form="beast";assertNull(TrainingRules.complete(p,"gravity",tier,NOW+60000));p.form="base";
        p.fusionPartner=new java.util.EnumMap<>(Profile.Stat.class);assertNull(TrainingRules.complete(p,"gravity",tier,NOW+60000));
    }
    @Test public void flightCreditsOnlyContinuousBoundedSamples(){
        assertEquals(6.5,TrainingRules.flightStep(true,true,6.5),0);
        assertEquals(12,TrainingRules.flightStep(true,true,12),0);
        assertEquals(0,TrainingRules.flightStep(false,true,6),0);
        assertEquals(0,TrainingRules.flightStep(true,false,6),0);
        assertEquals(0,TrainingRules.flightStep(false,false,6),0);
        assertEquals(0,TrainingRules.flightStep(true,true,12.01),0);
        assertEquals(0,TrainingRules.flightStep(true,true,-1),0);
        assertEquals(0,TrainingRules.flightStep(true,true,Double.NaN),0);
        assertEquals(0,TrainingRules.flightStep(true,true,Double.POSITIVE_INFINITY),0);
    }
    @Test public void cappedStatsAndPointsDoNotOverflow(){
        var p=ready();p.trainingPoints=9999;p.stats.put(Profile.Stat.STRENGTH,100);
        var reward=TrainingRules.complete(p,"weights",TrainingRules.tier(1),NOW);
        assertNotNull(reward);assertFalse(reward.attributeGained());assertEquals(1,reward.tp());assertEquals(10000,p.trainingPoints);
        assertEquals(1,reward.milestones());assertEquals(100,p.stat(Profile.Stat.STRENGTH));
    }
}
