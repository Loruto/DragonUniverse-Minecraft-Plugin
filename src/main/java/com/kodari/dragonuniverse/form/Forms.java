package com.kodari.dragonuniverse.form;
import com.kodari.dragonuniverse.character.Profile;import com.kodari.dragonuniverse.character.RaceProgression;import java.util.*;
public final class Forms {
 public record Form(String previous,Profile.Race race,int mastery,double multiplier,double drain){}
 public static final Map<String,Form> ALL=Map.ofEntries(
  Map.entry("super_saiyan",new Form("base",Profile.Race.SAIYAN,20,1.4,2)),
  Map.entry("super_saiyan_2",new Form("super_saiyan",Profile.Race.SAIYAN,100,1.65,3)),
  Map.entry("super_saiyan_3",new Form("super_saiyan_2",Profile.Race.SAIYAN,100,1.9,5)),
  Map.entry("super_saiyan_4",new Form("super_saiyan_3",Profile.Race.SAIYAN,100,2.25,5.5)),
  Map.entry("super_saiyan_god",new Form("super_saiyan_3",Profile.Race.SAIYAN,100,2.1,5)),
  Map.entry("super_saiyan_blue",new Form("super_saiyan_god",Profile.Race.SAIYAN,100,2.3,6)),
  Map.entry("ultra_instinct",new Form("base",null,100,2.65,8)),
  Map.entry("kaioken",new Form("base",null,20,1.3,2.5)),
  Map.entry("potential_unleashed",new Form("base",Profile.Race.HUMAN,20,1.5,2)),
  Map.entry("namekian_awakening",new Form("base",Profile.Race.NAMEKIAN,20,1.45,2)),
  Map.entry("majin_awakening",new Form("base",Profile.Race.MAJIN,20,1.45,2)),
  Map.entry("android_overdrive",new Form("base",Profile.Race.ANDROID,20,1.45,2)),
  Map.entry("final_form",new Form("base",Profile.Race.FRIEZA,20,1.5,2)),
  Map.entry("beast",new Form("potential_unleashed",Profile.Race.HUMAN,100,2.4,6)),
  Map.entry("orange_namekian",new Form("namekian_awakening",Profile.Race.NAMEKIAN,100,2.35,5.5)),
  Map.entry("pure_majin",new Form("majin_awakening",Profile.Race.MAJIN,100,2.3,5.5)),
  Map.entry("android_super",new Form("android_overdrive",Profile.Race.ANDROID,100,2.2,0)),
  Map.entry("golden_frieza",new Form("final_form",Profile.Race.FRIEZA,100,2.15,5)),
  Map.entry("black_frieza",new Form("golden_frieza",Profile.Race.FRIEZA,100,2.45,7)),
  Map.entry("great_ape",new Form("base",Profile.Race.SAIYAN,60,1.85,4)),
  Map.entry("legendary_super_saiyan",new Form("super_saiyan_2",Profile.Race.SAIYAN,100,2.45,8)),
  Map.entry("ultra_ego",new Form("super_saiyan_3",Profile.Race.SAIYAN,100,2.50,7)),
  Map.entry("ultra_instinct_sign",new Form("base",null,60,2.0,5)));
 public record AdvancedRequirement(int rank,int level){}
 public static final Map<String,AdvancedRequirement> ADVANCED=Map.of(
    "beast",new AdvancedRequirement(3,25),"orange_namekian",new AdvancedRequirement(3,25),
    "pure_majin",new AdvancedRequirement(3,25),"android_super",new AdvancedRequirement(3,25),
    "golden_frieza",new AdvancedRequirement(2,20),"black_frieza",new AdvancedRequirement(3,30),
    "great_ape",new AdvancedRequirement(2,12),"legendary_super_saiyan",new AdvancedRequirement(3,25),"ultra_ego",new AdvancedRequirement(3,30));
 public static boolean advancedReady(Profile p,String key){
    var r=ADVANCED.get(key);
    return r==null||RaceProgression.rank(p)>=r.rank()&&p.level()>=r.level()&&(ALL.get(key).previous().equals("base")||unlock(p,ALL.get(key).previous()));
 }
 public static String normalize(String s){return switch(s.toLowerCase(Locale.ROOT)){case "ssj","ssj1"->"super_saiyan";case "ssj2"->"super_saiyan_2";case "ssj3"->"super_saiyan_3";case "ssj4"->"super_saiyan_4";case "ssg","ssjg","ssjgod"->"super_saiyan_god";case "ssb","ssjblue"->"super_saiyan_blue";case "ui","mui"->"ultra_instinct";case "uis","ui_sign"->"ultra_instinct_sign";case "ape","oozaru"->"great_ape";case "lssj"->"legendary_super_saiyan";case "ue"->"ultra_ego";case "orange"->"orange_namekian";case "golden"->"golden_frieza";case "black"->"black_frieza";case "superandroid"->"android_super";case "purification"->"pure_majin";default->s.toLowerCase(Locale.ROOT);};}
 public static Profile.SaiyanPath pathFor(String key){return switch(key){case "super_saiyan_4"->Profile.SaiyanPath.PRIMAL;case "super_saiyan_god","super_saiyan_blue"->Profile.SaiyanPath.DIVINE;default->Profile.SaiyanPath.NONE;};}
 public static boolean pathMatches(Profile p,String key){var path=pathFor(key);return path==Profile.SaiyanPath.NONE||p.saiyanPath==path;}
 private static boolean earned(Profile p,String key){var f=ALL.get(key);return f!=null&&p.race!=null&&(f.race()==null||p.race==f.race())&&p.mastery.getOrDefault(f.previous(),0)>=f.mastery()&&advancedReady(p,key)&&(!key.equals("ultra_instinct")||(p.level()>=20&&p.mastery.getOrDefault("instinct",0)>=30))&&(!key.equals("ultra_instinct_sign")||(p.level()>=12&&p.mastery.getOrDefault("instinct",0)>=15));}
 public static boolean canChoose(Profile p,String key){return p.saiyanPath==Profile.SaiyanPath.NONE&&(key.equals("super_saiyan_4")||key.equals("super_saiyan_god"))&&earned(p,key);}
 public static boolean choose(Profile p,String key){if(!canChoose(p,key))return false;p.saiyanPath=pathFor(key);return true;}
 public static boolean grant(Profile p,String key){if(p.race==null||!ALL.containsKey(key))return false;var path=pathFor(key);if(path!=Profile.SaiyanPath.NONE){if(p.saiyanPath!=Profile.SaiyanPath.NONE&&p.saiyanPath!=path)return false;p.saiyanPath=path;}p.grantedForms.add(key);return true;}
 /** Old saves did not record an exclusive choice. Retain the most advanced existing route. */
 public static void migratePath(Profile p){if(p.saiyanPath!=Profile.SaiyanPath.NONE)return;int primal=p.mastery.getOrDefault("super_saiyan_4",0)+(p.grantedForms.contains("super_saiyan_4")?1:0);int god=p.mastery.getOrDefault("super_saiyan_god",0)+(p.grantedForms.contains("super_saiyan_god")?1:0);boolean blue=p.grantedForms.contains("super_saiyan_blue")||p.mastery.getOrDefault("super_saiyan_blue",0)>0;if(blue||god>0&&god>=primal)p.saiyanPath=Profile.SaiyanPath.DIVINE;else if(primal>0)p.saiyanPath=Profile.SaiyanPath.PRIMAL;}
 public static boolean unlock(Profile p,String key){return p.race!=null&&ALL.containsKey(key)&&pathMatches(p,key)&&(p.grantedForms.contains(key)||earned(p,key));}
 public static String requirements(Profile p,String key){var f=ALL.get(key);if(f==null)return "Unknown form";var path=pathFor(key);if(path!=Profile.SaiyanPath.NONE&&p.saiyanPath!=Profile.SaiyanPath.NONE&&p.saiyanPath!=path)return "Permanently locked: you chose the "+p.saiyanPath+" path";if(unlock(p,key))return "Unlocked";if(canChoose(p,key))return "Eligible: /transform choose "+key+" (permanent path choice)";return (f.race()==null?"Any race":f.race().name())+" | "+f.previous()+" mastery "+p.mastery.getOrDefault(f.previous(),0)+"/"+f.mastery()+(key.equals("ultra_instinct")?" | level "+p.level()+"/20 | base perfect guards "+p.mastery.getOrDefault("instinct",0)+"/30":"")+(key.equals("ultra_instinct_sign")?" | level "+p.level()+"/12 | base perfect guards "+p.mastery.getOrDefault("instinct",0)+"/15":"")+(path==Profile.SaiyanPath.NONE?"":" | requires "+path+" path")+(ADVANCED.containsKey(key)?" | racial rank "+RaceProgression.rank(p)+"/"+ADVANCED.get(key).rank()+" | level "+p.level()+"/"+ADVANCED.get(key).level()+" | prior form must be unlocked":"")+(key.equals("great_ape")?" | activation: full-moon night in Overworld, open space":"");}
 public static boolean instinct(String form){return form.equals("ultra_instinct")||form.equals("ultra_instinct_sign");}
 public static double dodgeChance(Profile p){if(!instinct(p.form))return 0;int mastery=Math.max(0,Math.min(100,p.mastery.getOrDefault(p.form,0)));return p.form.equals("ultra_instinct")?.65+.0025*mastery:.15+.002*mastery;}
 public static boolean lunarNight(long fullTime,long time){return Math.floorMod(Math.floorDiv(fullTime,24000L),8L)==0&&time>=13000&&time<23000;}
 public static double size(String form){return form.equals("great_ape")?1.8:1;}
 public static double incoming(Profile p){return p.form.equals("ultra_ego")?1.10:1;}
 public static double multiplier(Profile p){var f=ALL.get(p.form);return (f==null||p.form.equals("kaioken")?1:f.multiplier())*(Kaioken.compatible(p.form)?Kaioken.multiplier(p):1);}
}
