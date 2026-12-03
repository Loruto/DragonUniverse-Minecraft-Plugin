package com.kodari.dragonuniverse.rpg;

import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.character.Stats;
import java.util.List;

/** Repeatable training with bounded permanent attribute gains and shared recovery. */
public final class TrainingRules {
    private TrainingRules(){}
    public static final int MILESTONE_CAP=10;
    public static final long RECOVERY_MS=60_000;
    public record Tier(int number,String label,int level,int previousSessions,int seconds,
                       int staminaPerSecond,int kills,int distance,int xp,int tp){}
    public static final List<Tier> TIERS=List.of(
        new Tier(1,"Initiate",1,0,20,8,3,60,40,3),
        new Tier(2,"Adept",8,3,25,10,5,100,75,5),
        new Tier(3,"Master",16,6,30,12,8,160,120,8));
    public static Tier tier(int number){return number>=1&&number<=TIERS.size()?TIERS.get(number-1):null;}
    public static int milestones(Profile p,String type){return Math.max(0,Math.min(MILESTONE_CAP,p.specialTraining.getOrDefault(type,0)));}
    public static boolean unlocked(Profile p,String type,Tier tier){
        return tier!=null&&RpgRules.TRAINING.containsKey(type)&&p.race!=null&&p.level()>=tier.level()&&milestones(p,type)>=tier.previousSessions();
    }
    public static long recovery(Profile p,long now){
        if(p.lastTraining<=0)return 0;
        long elapsed=Math.max(0,now-p.lastTraining);
        return (Math.max(0,RECOVERY_MS-elapsed)+999)/1000;
    }
    public static boolean eligible(Profile p,String type,Tier tier,long now){
        return unlocked(p,type,tier)&&p.fusionPartner==null&&p.form.equals("base")&&p.kaioken==0&&recovery(p,now)==0;
    }
    public record Reward(int xp,int tp,boolean attributeGained,int milestones){}
    public static Reward complete(Profile p,String type,Tier tier,long now){
        if(!eligible(p,type,tier,now))return null;
        var stat=RpgRules.TRAINING.get(type);int n=milestones(p,type);
        boolean gain=n<MILESTONE_CAP&&p.stat(stat)<Stats.CAP;
        if(n<MILESTONE_CAP)p.specialTraining.put(type,++n);
        if(gain)p.stats.put(stat,p.stat(stat)+1);
        int beforeXp=p.xp,beforeTp=p.trainingPoints;
        p.reward(tier.xp());p.trainingPoints=(int)Math.min(10000L,(long)p.trainingPoints+tier.tp());
        p.lastTraining=now;
        return new Reward(p.xp-beforeXp,Math.max(0,p.trainingPoints-beforeTp),gain,n);
    }
    /** Credit only a bounded sample with uninterrupted Ki flight at both endpoints. */
    public static double flightStep(boolean previouslyFlying,boolean currentlyFlying,double distance){
        return previouslyFlying&&currentlyFlying&&Double.isFinite(distance)&&distance>=0&&distance<=12?distance:0;
    }
    public static int goal(String type,Tier tier){
        return switch(type){case "weights"->tier.kills();case "flight"->tier.distance();default->tier.seconds();};
    }
    public static String objective(String type,Tier tier){
        return switch(type){
            case "meditation"->"Sneak in place for "+tier.seconds()+" seconds without taking damage.";
            case "gravity"->GravityRules.intensity(tier.number()).g()+"g for "+tier.seconds()+" seconds; "+tier.staminaPerSecond()+" stamina/sec.";
            case "weights"->"Defeat "+tier.kills()+" hostile mobs within two minutes while wearing weights.";
            case "flight"->"Fly under your own Ki for "+tier.distance()+" blocks within two minutes.";
            default->"Unknown training";
        };
    }
}
