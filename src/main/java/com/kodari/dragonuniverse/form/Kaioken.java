package com.kodari.dragonuniverse.form;
import com.kodari.dragonuniverse.character.*;
/** Independent additive state; tier is a name, not a literal damage factor. */
public final class Kaioken {
 public static final int[] TIERS={1,2,3,10,20};
 public record Tier(int mastery,double multiplier,double ki,double stamina,int strain,double health){}
 public static Tier tier(int n){return switch(n){case 1->new Tier(0,1.30,2.5,4,2,.5);case 2->new Tier(20,1.45,4,6,3,.8);case 3->new Tier(40,1.60,6,9,5,1.2);case 10->new Tier(75,1.90,10,15,9,2);case 20->new Tier(100,2.20,16,24,16,3);default->null;};}
 public static boolean unlocked(Profile p,int n){var t=tier(n);return t!=null&&Forms.unlock(p,"kaioken")&&p.mastery.getOrDefault("kaioken",0)>=t.mastery();}
 public static boolean compatible(String form){return !form.equals("ultra_instinct");}
 public static double multiplier(Profile p){var t=tier(p.kaioken);return t==null?1:t.multiplier();}
 private static double mitigation(Profile p){return 1-.25*p.mastery.getOrDefault("kaioken",0)/100.0-.15*Stats.effective(p.stat(Profile.Stat.ENDURANCE))/57.0;}
 public static double kiDrain(Profile p){var t=tier(p.kaioken);return t==null||p.infiniteKi()?0:t.ki()*Stats.kiEfficiency(p);}
 public static double staminaDrain(Profile p){var t=tier(p.kaioken);return t==null?0:t.stamina()*mitigation(p);}
 public static double healthDrain(Profile p){var t=tier(p.kaioken);return t==null?0:t.health()*mitigation(p)*(1+p.strain/100.0);}
 public static int strainGain(Profile p){var t=tier(p.kaioken);return t==null?0:Math.max(1,(int)Math.ceil(t.strain()*mitigation(p)));}
 public static boolean canStart(Profile p,int n){return unlocked(p,n)&&compatible(p.form)&&p.strain<30&&p.stamina>=20&&p.hasKi(20);}
 public static String label(Profile p){return p.form.replace('_',' ')+(p.kaioken>0?" + Kaioken x"+p.kaioken+" | Strain "+p.strain+"%":p.strain>0?" | Recovery "+p.strain+"%":"");}
 public static String skin(Profile p){return p.form.equals("base")&&p.kaioken>0?"kaioken":p.form;}
}
