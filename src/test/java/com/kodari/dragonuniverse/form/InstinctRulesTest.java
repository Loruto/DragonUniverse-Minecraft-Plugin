package com.kodari.dragonuniverse.form;
import com.kodari.dragonuniverse.character.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class InstinctRulesTest {
    private Profile full(){
        var p=new Profile();p.race=Profile.Race.SAIYAN;p.form="ultra_instinct";return p;
    }
    @Test public void ordinaryMobsAndWeakerOrEqualFightersNeverHit(){
        var p=full();double own=InstinctRules.power(p);
        p.ki=0;p.stamina=0;
        assertTrue(InstinctRules.evade(p,0,.999999));
        assertTrue(InstinctRules.evade(p,own*.99,.999999));
        assertTrue(InstinctRules.evade(p,own,.999999));
    }
    @Test public void strongerFightersCanHitButNotEveryAttack(){
        var p=full();double own=InstinctRules.power(p);
        double chance=InstinctRules.fullChance(p,own*1.01);
        assertTrue(chance>.60&&chance<.65);
        assertTrue(InstinctRules.evade(p,own*2,0));
        assertFalse(InstinctRules.evade(p,own*2,.99));
        assertEquals(.35,InstinctRules.fullChance(p,own*1000),1e-8);
        p.mastery.put(p.form,100);
        assertTrue(InstinctRules.fullChance(p,own*1.01)>chance);
    }
    @Test public void signIsNotFullImmunityAndSuppressionAffectsPower(){
        var p=full();double own=InstinctRules.power(p);
        p.release=50;assertEquals(own*.5,InstinctRules.power(p),1e-8);
        p.form="ultra_instinct_sign";assertFalse(InstinctRules.evade(p,0,0));
        assertEquals(.15,Forms.dodgeChance(p),1e-8);
        assertTrue(InstinctRules.bossPower(600,20)>InstinctRules.bossPower(85,7));
    }
}
