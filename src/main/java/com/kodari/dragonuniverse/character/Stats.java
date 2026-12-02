package com.kodari.dragonuniverse.character;
import com.kodari.dragonuniverse.rpg.RpgRules;
import static com.kodari.dragonuniverse.character.Profile.Stat.*;
/** One source of truth for gameplay and the character menu. */
public final class Stats {
 private Stats(){}
 public static final int CAP=100;
 public static double effective(int value){int n=Math.max(0,Math.min(CAP,value)-1);return Math.min(n,24)+Math.min(Math.max(0,n-24),35)*.6+Math.max(0,n-59)*.3;}
 private static double e(Profile p,Profile.Stat s){double own=effective(p.stat(s));return p.fusionPartner==null?own:com.kodari.dragonuniverse.fusion.FusionMath.combined(own,effective(p.fusionPartner.getOrDefault(s,1)),p.fusionMethod);}
 public static double healthBonus(Profile p){return e(p,VITALITY)*.8+RacialLegacies.health(p);}
 public static double melee(Profile p){return (1+e(p,STRENGTH)*.035)*(p.fusionMethod==null?1:com.kodari.dragonuniverse.fusion.FusionMath.multiplier(p.fusionMethod))*(1+p.zenkai*.02)*RpgRules.offense(p)*RpgRules.melee(p)*RacialLegacies.melee(p);}
 public static double energy(Profile p){return (1+e(p,KI_POWER)*.04)*(p.fusionMethod==null?1:com.kodari.dragonuniverse.fusion.FusionMath.multiplier(p.fusionMethod))*(1+p.zenkai*.02)*RpgRules.offense(p)*RpgRules.energy(p)*RacialLegacies.energy(p);}
 public static double speedBonus(Profile p){return Math.min(.35,e(p,AGILITY)*.006+(p.trait.equals("swift")?.04:0));}
 public static double kiEfficiency(Profile p){return RpgRules.efficiency(p)/(1+e(p,KI_CONTROL)*.025);}
 public static double maxKi(Profile p){return (100+e(p,SPIRIT)*10)*(p.flaw.equals("low_reserves")?.9:1);}
 public static double maxStamina(Profile p){return (100+e(p,ENDURANCE)*5)*(p.trait.equals("iron_will")?1.08:1);}
 public static double incoming(Profile p){return (1-Math.min(.30,e(p,ENDURANCE)*.005))*RpgRules.incoming(p)*RacialLegacies.incoming(p);}
 public static double kiRegen(Profile p){return 2+e(p,SPIRIT)*.12;}
 public static double staminaRegen(Profile p){return (5+e(p,ENDURANCE)*.10)*(p.flaw.equals("slow_recovery")?.85:1);}
 public static double dashSpeed(Profile p){return 1.7*(1+speedBonus(p));}
 public static long threshold(int level){long n=Math.max(0L,(long)level-1);return 100*n+15*n*(n-1);}
 public static int level(int xp){int lo=1,hi=20000;while(lo<hi){int mid=(lo+hi+1)/2;if(threshold(mid)<=Math.max(0,xp))lo=mid;else hi=mid-1;}return lo;}
 public static int xpIntoLevel(int xp){return (int)(xp-threshold(level(xp)));}
 public static int xpForNext(int xp){int l=level(xp);return (int)(threshold(l+1)-threshold(l));}
 public static double power(Profile p){return 100+30*e(p,STRENGTH)+28*e(p,KI_POWER)+16*e(p,VITALITY)+12*e(p,AGILITY)+15*e(p,KI_CONTROL)+15*e(p,SPIRIT)+16*e(p,ENDURANCE);}
 public static String benefit(Profile p,Profile.Stat s){return switch(s){case STRENGTH->String.format(java.util.Locale.ROOT,"Melee x%.2f",melee(p));case VITALITY->String.format(java.util.Locale.ROOT,"+%.1f max HP",healthBonus(p));case AGILITY->String.format(java.util.Locale.ROOT,"+%.1f%% movement/dash",speedBonus(p)*100);case KI_POWER->String.format(java.util.Locale.ROOT,"Energy damage x%.2f",energy(p));case KI_CONTROL->p.infiniteKi()?"Infinite Ki; no Ki costs":String.format(java.util.Locale.ROOT,"%.1f%% Ki cost reduction",(1-kiEfficiency(p))*100);case SPIRIT->p.infiniteKi()?"Infinite Ki (Spirit still affects power)":String.format(java.util.Locale.ROOT,"%.0f max Ki / %.1f regen",maxKi(p),kiRegen(p));case ENDURANCE->String.format(java.util.Locale.ROOT,"%.0f stamina / %.1f%% reduction",maxStamina(p),(1-incoming(p))*100);};}
}
