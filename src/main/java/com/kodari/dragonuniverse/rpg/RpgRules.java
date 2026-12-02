package com.kodari.dragonuniverse.rpg;
import java.util.*;
import com.kodari.dragonuniverse.character.Profile;
/** Pure progression and combat rules, independent of the server API. */
public final class RpgRules {
 private RpgRules(){}
 public record Stage(String id,String saga,String boss,int level,int kills,int health,int xp,int tp,int color){}
 public static final List<Stage> STAGES=List.of(
 new Stage("raditz","Saiyan Saga","Raditz",2,5,85,200,8,0x523823),
 new Stage("nappa","Saiyan Saga","Nappa",4,8,115,300,10,0xC7A151),
 new Stage("vegeta","Saiyan Saga","Vegeta",6,10,145,400,12,0x354A9F),
 new Stage("frieza","Namek Saga","Frieza",9,12,200,650,18,0xB28DE7),
 new Stage("cell","Android Saga","Perfect Cell",13,15,275,1000,25,0x58B54D),
 new Stage("buu","Majin Saga","Majin Buu",17,18,340,1500,32,0xF18BAF),
 new Stage("beerus","Divine Saga","Beerus",22,20,450,2200,40,0x9E6BC9),
 new Stage("jiren","Universal Saga","Jiren",28,25,600,3500,50,0xCF4D42));
 public static final List<String> TRAITS=List.of("prodigy","iron_will","ki_affinity","natural_warrior","swift","resilient");
 public static final List<String> FLAWS=List.of("slow_learner","fragile","poor_control","reckless","slow_recovery","low_reserves");
 public static final Map<String,Profile.Stat> TRAINING=Map.of("meditation",Profile.Stat.KI_CONTROL,"gravity",Profile.Stat.ENDURANCE,"weights",Profile.Stat.STRENGTH,"flight",Profile.Stat.AGILITY);
 public static boolean validName(String s){return s!=null&&s.matches("[A-Za-z][A-Za-z0-9 _-]{2,19}");}
 public static boolean create(Profile p,String name,Random random){if(p.race==null||!p.trait.isEmpty()||!validName(name))return false;p.characterName=name;p.trait=TRAITS.get(random.nextInt(TRAITS.size()));p.flaw=FLAWS.get(random.nextInt(FLAWS.size()));com.kodari.dragonuniverse.character.Surnames.ensure(p,random);return true;}
 public static Stage stage(Profile p){return p.campaignStage>=0&&p.campaignStage<STAGES.size()?STAGES.get(p.campaignStage):null;}
 public static boolean ready(Profile p){Stage s=stage(p);return s!=null&&p.race!=null&&p.level()>=s.level&&p.campaignKills>=s.kills;}
 public static void kill(Profile p){Stage s=stage(p);if(s!=null)p.campaignKills=Math.min(s.kills,p.campaignKills+1);}
 public static boolean complete(Profile p,String id){Stage s=stage(p);if(s==null||!s.id.equals(id)||!ready(p))return false;p.campaignStage++;p.campaignKills=0;p.reward(s.xp);p.trainingPoints=Math.min(10000,p.trainingPoints+s.tp);return true;}
 public static double release(Profile p){return Math.max(.1,Math.min(1,p.release/100.0));}
 public static double offense(Profile p){return .25+.75*release(p);}
 public static double melee(Profile p){return (p.trait.equals("natural_warrior")?1.08:1)*(p.flaw.equals("reckless")?1.03:1);}
 public static double energy(Profile p){return p.trait.equals("ki_affinity")?1.08:1;}
 public static double incoming(Profile p){return (p.trait.equals("resilient")?.95:1)*(p.flaw.equals("fragile")?1.08:1)*(p.flaw.equals("reckless")?1.04:1);}
 public static double efficiency(Profile p){return (p.trait.equals("ki_affinity")?.95:1)*(p.flaw.equals("poor_control")?1.1:1);}
 public static int xp(Profile p,int base){return (int)Math.min(Integer.MAX_VALUE,Math.max(1,Math.round(base*(p.trait.equals("prodigy")?1.1:1)*(p.flaw.equals("slow_learner")?.9:1))));}
 public static boolean train(Profile p,String type){var stat=TRAINING.get(type);if(stat==null||p.specialTraining.getOrDefault(type,0)>=10)return false;p.specialTraining.merge(type,1,Integer::sum);p.trainingPoints=Math.min(10000,p.trainingPoints+3);p.reward(40);if(p.stat(stat)<100)p.stats.put(stat,p.stat(stat)+1);return true;}
 public static double clashBoost(double initial){return Math.max(1,initial*.12);}
}
