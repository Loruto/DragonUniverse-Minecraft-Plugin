package com.kodari.dragonuniverse.character;

import java.util.List;
import com.kodari.dragonuniverse.character.Profile.Race;
import com.kodari.dragonuniverse.rpg.RpgRules;

/** NPC mentor legacies and campaign boss echoes. No player or live entity is consumed. */
public final class RacialLegacies {
    private RacialLegacies(){}
    public record Step(String name,int level,int rank,int cost,int meditation,int chapter,String benefit){}
    private static final List<Step> NAMEKIAN=List.of(
        new Step("Warrior's Legacy",15,2,15,3,0,"+5% energy damage, +2 max HP"),
        new Step("Elder's Legacy",22,3,25,6,0,"+10% energy damage, +4 max HP total"),
        new Step("Ancient Legacy",30,3,40,9,0,"+15% energy damage, +6 max HP total"));
    private static final List<Step> MAJIN=List.of(
        new Step("Frieza's Echo",15,2,15,0,4,"+6% energy damage"),
        new Step("Cell's Echo",22,3,25,0,5,"+6% melee damage"),
        new Step("Buu's Echo",30,3,40,0,6,"6% less incoming combat damage"));
    public static List<Step> steps(Race race){return race==Race.NAMEKIAN?NAMEKIAN:race==Race.MAJIN?MAJIN:List.of();}
    public static boolean supported(Race race){return !steps(race).isEmpty();}
    public static int count(Profile p){return Math.max(0,Math.min(3,p.race==Race.NAMEKIAN?p.namekianLegacies:p.race==Race.MAJIN?p.majinEssences:0));}
    public static Step next(Profile p){var steps=steps(p.race);int n=count(p);return n<steps.size()?steps.get(n):null;}
    public static boolean eligible(Profile p,Step step){
        return step!=null&&step.equals(next(p))&&!p.characterName.isBlank()&&!p.trait.isBlank()
            &&p.fusionPartner==null&&p.form.equals("base")&&p.kaioken==0
            &&p.level()>=step.level()&&RaceProgression.rank(p)>=step.rank()
            &&p.trainingPoints>=step.cost()&&p.specialTraining.getOrDefault("meditation",0)>=step.meditation()
            &&p.campaignStage>=step.chapter();
    }
    public static boolean claim(Profile p,Race expectedRace,int expectedStep,boolean mentorNearby){
        if(p.race!=expectedRace||count(p)+1!=expectedStep||p.race==Race.NAMEKIAN&&!mentorNearby)return false;
        Step step=next(p);if(!eligible(p,step))return false;
        p.trainingPoints-=step.cost();
        return setCount(p,expectedStep);
    }
    public static boolean setCount(Profile p,int n){
        if(!supported(p.race)||p.fusionPartner!=null||n<0||n>3)return false;
        if(p.race==Race.NAMEKIAN)p.namekianLegacies=n;else p.majinEssences=n;
        return true;
    }
    private static int effective(Profile p){return p.fusionPartner==null?count(p):0;}
    public static double health(Profile p){return p.race==Race.NAMEKIAN?2.0*effective(p):0;}
    public static double energy(Profile p){return p.race==Race.NAMEKIAN?1+.05*effective(p):p.race==Race.MAJIN&&effective(p)>=1?1.06:1;}
    public static double melee(Profile p){return p.race==Race.MAJIN&&effective(p)>=2?1.06:1;}
    public static double incoming(Profile p){return p.race==Race.MAJIN&&effective(p)>=3?.94:1;}
    public static String bossRequirement(Step step){
        return step.chapter()>0&&step.chapter()<=RpgRules.STAGES.size()?RpgRules.STAGES.get(step.chapter()-1).boss():"";
    }
}
