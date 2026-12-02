package com.kodari.dragonuniverse.character;
import java.util.*;
public final class Profile {
 public enum Race { SAIYAN,HUMAN,NAMEKIAN,MAJIN,ANDROID,FRIEZA }
 public enum Stat { STRENGTH,VITALITY,AGILITY,KI_POWER,KI_CONTROL,SPIRIT,ENDURANCE }
 public enum SaiyanPath { NONE, PRIMAL, DIVINE }
 public SaiyanPath saiyanPath=SaiyanPath.NONE;
 public Race race;
 public final EnumMap<Race,Integer> racialRanks=new EnumMap<>(Race.class);
 public int namekianLegacies, majinEssences;
 public String surname="", surnameRarity="";
 public String fullName(){return surname.isBlank()?characterName:characterName+" "+surname;}
 public long racialSkillReadyAt;
 public transient long racialSkillUntil;
 public transient Race racialSkillRace;
 public transient boolean forcedGreatApe;
 public String characterName="", trait="", flaw="";
 public int campaignStage, campaignKills, release=100;
 public long lastSenzu, lastTraining;
 public final Map<String,Integer> specialTraining=new HashMap<>(); public final EnumMap<Stat,Integer> stats=new EnumMap<>(Stat.class);
 public final Set<String> grantedForms=new HashSet<>(), grantedTechniques=new HashSet<>();
 public final Map<String,Integer> mastery=new HashMap<>(), techniqueMastery=new HashMap<>(); public String selectedTechnique="kiblast"; public int xp, points=5; public double ki=100, stamina=100; public String form="base"; public int kaioken=0, strain=0;
 public transient Race fusionPartnerRace; public transient EnumMap<Stat,Integer> fusionPartner; public transient com.kodari.dragonuniverse.fusion.FusionMath.Method fusionMethod;
 public int zenkai, trainingPoints, trainingKills; public long lastZenkai;
 public Profile(){for(Stat s:Stat.values())stats.put(s,1);}
 public int stat(Stat s){return stats.getOrDefault(s,1);}
 public double maxKi(){return Stats.maxKi(this);}
 // Keep persisted values finite. A mixed-race fusion has finite Ki regardless of its randomly assigned arms controller.
 public boolean infiniteKi(){return race==Race.ANDROID&&(fusionPartner==null||fusionPartnerRace==Race.ANDROID);}
 public boolean hasKi(double amount){return Double.isFinite(amount)&&amount>=0&&(infiniteKi()||ki>=amount);}
 public boolean spendKi(double amount){if(!hasKi(amount))return false;if(!infiniteKi())ki=Math.max(0,ki-amount);else ki=maxKi();return true;}
 public void tickKi(double drain,double regen){if(infiniteKi()){ki=maxKi();return;}if(!Double.isFinite(ki))ki=0;if(!Double.isFinite(drain)||!Double.isFinite(regen))return;ki=Math.max(0,Math.min(maxKi(),ki+(drain>0?-drain:regen)));}
 public String kiLabel(){return infiniteKi()?"∞":(int)ki+"/"+(int)maxKi();}
 public double maxStamina(){return Stats.maxStamina(this);}
 public double power(){return Stats.power(this);}
 public int level(){return Stats.level(xp);}
 public void grantPoints(int amount){points=(int)Math.min(Integer.MAX_VALUE,(long)points+Math.max(0,amount));}
 public void reward(int amount){if(amount>0)amount=com.kodari.dragonuniverse.rpg.RpgRules.xp(this,amount);int old=level();xp=(int)Math.min(Integer.MAX_VALUE,(long)xp+Math.max(0,amount));grantPoints(3*(level()-old));}
 public boolean spend(Stat s){return spend(s,1)>0;}
 public int spend(Stat s,int count){int n=Math.max(0,Math.min(Math.min(points,count),Stats.CAP-stat(s)));points-=n;stats.put(s,stat(s)+n);return n;}
}
