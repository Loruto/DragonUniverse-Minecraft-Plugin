package com.kodari.dragonuniverse.character;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.kodari.dragonuniverse.character.Profile.Race.*;

public class RaceProgressionTest {
    private Profile ready(Profile.Race race){
        var p=new Profile();p.race=race;p.characterName="Warrior";p.trait="swift";
        p.xp=(int)Stats.threshold(20);p.trainingPoints=100;
        p.zenkai=3;p.mastery.put("base",100);
        for(String trial:java.util.List.of("meditation","gravity","weights","flight"))p.specialTraining.put(trial,6);
        return p;
    }
    @Test public void allSixRacesHaveThreeSequentialPurchases(){
        for(var race:Profile.Race.values()){
            var p=ready(race);
            assertFalse(RaceProgression.purchase(p,3,race));
            for(int rank=1;rank<=3;rank++){
                assertTrue(RaceProgression.purchase(p,rank,race));
                assertEquals(rank,RaceProgression.rank(p));
                assertFalse(RaceProgression.purchase(p,rank,race));
            }
            assertEquals(15,p.trainingPoints);assertNull(RaceProgression.next(p));
        }
    }
    @Test public void purchasesRequireCorrectRaceTrialAndPoints(){
        var p=ready(SAIYAN);p.zenkai=0;
        assertFalse(RaceProgression.purchase(p,1,SAIYAN));
        p.zenkai=1;p.trainingPoints=9;
        assertFalse(RaceProgression.purchase(p,1,SAIYAN));
        p.trainingPoints=10;p.xp=0;
        assertFalse(RaceProgression.purchase(p,1,SAIYAN));
        p.xp=(int)Stats.threshold(5);
        assertFalse(RaceProgression.purchase(p,1,HUMAN));
        assertTrue(RaceProgression.purchase(p,1,SAIYAN));
        assertEquals(0,p.trainingPoints);
        p.race=HUMAN;assertEquals(0,RaceProgression.rank(p));
        p.race=SAIYAN;assertEquals(1,RaceProgression.rank(p));
    }
    @Test public void rankBonusesAreRealAndAndroidKiRemainsInfinite(){
        for(var race:Profile.Race.values()){
            var p=ready(race);assertTrue(RaceProgression.setRank(p,3));
            switch(race){
                case SAIYAN -> {assertEquals(1.30,RacialTraits.melee(p,.3),1e-8);assertEquals(1,RacialTraits.melee(p,.31),0);}
                case HUMAN -> assertEquals(5,RacialTraits.mastery(p,1));
                case NAMEKIAN -> assertEquals(.75,RacialTraits.regeneration(p),0);
                case MAJIN -> assertEquals(.84,RacialTraits.incoming(p),1e-8);
                case ANDROID -> {assertTrue(p.infiniteKi());assertEquals(1.24,RacialTraits.staminaRecovery(p),1e-8);assertTrue(p.spendKi(1e8));}
                case FRIEZA -> assertEquals(.76,RacialTraits.kiCost(p),1e-8);
            }
            p.fusionPartner=new java.util.EnumMap<>(Profile.Stat.class);
            assertEquals(0,RaceProgression.effectiveRank(p));assertFalse(RaceProgression.setRank(p,1));
        }
    }
    @Test public void adminRankBoundsAndUncreatedCharacter(){
        var p=new Profile();assertFalse(RaceProgression.setRank(p,3));
        p=ready(ANDROID);assertFalse(RaceProgression.setRank(p,4));assertFalse(RaceProgression.setRank(p,-1));
        p.trait="";assertFalse(RaceProgression.purchase(p,1,ANDROID));
    }
}
