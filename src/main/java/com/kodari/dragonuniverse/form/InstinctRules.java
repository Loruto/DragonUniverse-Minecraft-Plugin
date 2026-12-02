package com.kodari.dragonuniverse.form;

import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.rpg.RpgRules;

/** Full Ultra Instinct compares released combat power. Ordinary mobs cannot land attacks. */
public final class InstinctRules {
    private InstinctRules(){}
    public static double power(Profile p){return p.power()*Forms.multiplier(p)*RpgRules.release(p);}
    public static double bossPower(double maxHealth,double attack){
        return Math.max(100,Math.max(0,maxHealth)*10+Math.max(0,attack)*50);
    }
    public static double fullChance(Profile defender,double attackerPower){
        if(!"ultra_instinct".equals(defender.form))return 0;
        double own=Math.max(1,power(defender));
        if(attackerPower<=own)return 1;
        double mastery=Math.max(0,Math.min(100,defender.mastery.getOrDefault(defender.form,0)))/100.0;
        return Math.max(.35,Math.min(.90,(.65+.25*mastery)/Math.sqrt(attackerPower/own)));
    }
    public static boolean evade(Profile defender,double attackerPower,double roll){
        return roll>=0&&roll<fullChance(defender,attackerPower);
    }
}
