package com.kodari.dragonuniverse.character;

import java.util.List;
import com.kodari.dragonuniverse.character.Profile.Race;

/** Permanent racial advancement. All requirements use existing earned progression. */
public final class RaceProgression {
    private RaceProgression(){}
    public static final int MAX_RANK=3;
    public record Tier(int rank,String name,int level,int cost,String trial,int target,String benefit){}
    public static int rank(Profile p){
        return p.race==null?0:Math.max(0,Math.min(MAX_RANK,p.racialRanks.getOrDefault(p.race,0)));
    }
    // New racial bonuses are suspended in a fused body, independent of the randomized arms role.
    public static int effectiveRank(Profile p){return p.fusionPartner==null?rank(p):0;}
    public static List<Tier> tiers(Race race){
        if(race==null)return List.of();
        return switch(race){
            case SAIYAN -> List.of(
                new Tier(1,"Battle Instinct",5,10,"zenkai",1,"+22% melee at 30% health or less"),
                new Tier(2,"Warrior Blood",12,25,"zenkai",2,"+26% melee at 30% health or less"),
                new Tier(3,"Elite Saiyan",20,50,"zenkai",3,"+30% melee at 30% health or less"));
            case HUMAN -> List.of(
                new Tier(1,"Disciplined Fighter",5,10,"base",20,"+2 mastery per ordinary training gain"),
                new Tier(2,"Martial Master",12,25,"base",50,"+3 mastery per ordinary training gain"),
                new Tier(3,"Limit Breaker",20,50,"base",100,"+4 mastery per ordinary training gain"));
            case NAMEKIAN -> List.of(
                new Tier(1,"Restorative Spirit",5,10,"meditation",1,"0.40 HP/sec natural regeneration"),
                new Tier(2,"Deep Renewal",12,25,"meditation",3,"0.55 HP/sec natural regeneration"),
                new Tier(3,"Ancient Wisdom",20,50,"meditation",6,"0.75 HP/sec natural regeneration"));
            case MAJIN -> List.of(
                new Tier(1,"Elastic Body",5,10,"gravity",1,"12% racial damage resistance"),
                new Tier(2,"Resilient Form",12,25,"gravity",3,"14% racial damage resistance"),
                new Tier(3,"Majin Constitution",20,50,"gravity",6,"16% racial damage resistance"));
            case ANDROID -> List.of(
                new Tier(1,"Servo Upgrade",5,10,"weights",1,"8% faster stamina recovery"),
                new Tier(2,"Reinforced Chassis",12,25,"weights",3,"16% faster stamina recovery"),
                new Tier(3,"Optimized Reactor",20,50,"weights",6,"24% faster stamina recovery"));
            case FRIEZA -> List.of(
                new Tier(1,"Energy Adaptation",5,10,"flight",1,"18% racial technique Ki cost reduction"),
                new Tier(2,"Imperial Control",12,25,"flight",3,"21% racial technique Ki cost reduction"),
                new Tier(3,"Perfect Efficiency",20,50,"flight",6,"24% racial technique Ki cost reduction"));
        };
    }
    public static Tier next(Profile p){
        int r=rank(p);
        return p.race==null||r>=MAX_RANK?null:tiers(p.race).get(r);
    }
    public static int progress(Profile p,Tier t){
        return switch(t.trial()){
            case "zenkai" -> p.zenkai;
            case "base" -> p.mastery.getOrDefault("base",0);
            default -> p.specialTraining.getOrDefault(t.trial(),0);
        };
    }
    public static String trialLabel(Tier t){
        return switch(t.trial()){
            case "zenkai" -> "Earn Zenkai recoveries";
            case "base" -> "Base form mastery";
            default -> "Complete /specialtrain "+t.trial();
        };
    }
    public static boolean eligible(Profile p,Tier t){
        return t!=null&&t.equals(next(p))&&!p.characterName.isBlank()&&!p.trait.isBlank()
            &&p.fusionPartner==null&&p.level()>=t.level()&&p.trainingPoints>=t.cost()&&progress(p,t)>=t.target();
    }
    public static boolean purchase(Profile p,int expectedRank,Race expectedRace){
        Tier t=next(p);
        if(p.race!=expectedRace||t==null||t.rank()!=expectedRank||!eligible(p,t))return false;
        p.trainingPoints-=t.cost();p.racialRanks.put(p.race,t.rank());return true;
    }
    public static boolean setRank(Profile p,int rank){
        if(p.race==null||rank<0||rank>MAX_RANK||p.fusionPartner!=null)return false;
        p.racialRanks.put(p.race,rank);return true;
    }
}
