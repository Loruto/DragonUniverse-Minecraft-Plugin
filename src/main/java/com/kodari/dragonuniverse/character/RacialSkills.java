package com.kodari.dragonuniverse.character;

/** Base-only, rank-two racial skills. Cooldown persists; active buffs do not. */
public final class RacialSkills {
    private RacialSkills(){}
    public record Skill(String name,String description,int stamina,int ki,int duration,int cooldown){}
    public record Result(boolean success,String message,double heal){}
    public static Skill skill(Profile.Race race){
        if(race==null)return null;
        return switch(race){
            case SAIYAN -> new Skill("Last Stand","15% more melee at or below 30% health for 6s",20,0,6,40);
            case HUMAN -> new Skill("Ki Focus","Restore up to 30 Ki instantly",20,0,0,40);
            case NAMEKIAN -> new Skill("Renewal","Restore up to 6 HP instantly",0,25,0,45);
            case MAJIN -> new Skill("Elastic Guard","20% less incoming combat damage for 5s",20,0,5,40);
            case ANDROID -> new Skill("Overclock","20% more technique damage for 6s",30,0,6,40);
            case FRIEZA -> new Skill("Imperial Precision","25% lower technique Ki cost for 8s",15,0,8,40);
        };
    }
    public static void cancel(Profile p){p.racialSkillUntil=0;p.racialSkillRace=null;}
    public static boolean active(Profile p,Profile.Race race,long now){
        return p.race==race&&p.racialSkillRace==race&&p.racialSkillUntil>now
            &&RaceProgression.effectiveRank(p)>=2&&p.form.equals("base")&&p.kaioken==0;
    }
    public static long remaining(Profile p,long now){return Math.max(0,(p.racialSkillReadyAt-now+999)/1000);}
    private static Result fail(String why){return new Result(false,why,0);}
    public static Result activate(Profile p,double health,double maxHealth,long now){
        Skill skill=skill(p.race);
        if(skill==null||RaceProgression.effectiveRank(p)<2||p.characterName.isBlank()||p.trait.isBlank())
            return fail("Requires a completed character and racial rank 2.");
        if(!p.form.equals("base")||p.kaioken!=0||p.fusionPartner!=null)
            return fail("Racial skills require unfused base form without Kaioken.");
        if(p.racialSkillReadyAt>now)return fail("Racial skill cooldown: "+remaining(p,now)+"s.");
        if(!Double.isFinite(health)||!Double.isFinite(maxHealth)||health<=0||maxHealth<=0||health>maxHealth)
            return fail("Invalid health state.");
        if(!Double.isFinite(p.stamina)||p.stamina<skill.stamina()||!p.hasKi(skill.ki()))
            return fail("Not enough stamina or Ki.");
        if(p.race==Profile.Race.SAIYAN&&health/maxHealth>.30)return fail("Last Stand requires 30% health or less.");
        if(p.race==Profile.Race.HUMAN&&p.ki>=p.maxKi())return fail("Your Ki is already full.");
        if(p.race==Profile.Race.NAMEKIAN&&health>=maxHealth)return fail("Your health is already full.");
        p.stamina-=skill.stamina();p.spendKi(skill.ki());
        p.racialSkillReadyAt=now+skill.cooldown()*1000L;
        cancel(p);
        if(skill.duration()>0){p.racialSkillRace=p.race;p.racialSkillUntil=now+skill.duration()*1000L;}
        if(p.race==Profile.Race.HUMAN)p.ki=Math.min(p.maxKi(),p.ki+30);
        double heal=p.race==Profile.Race.NAMEKIAN?Math.min(6,maxHealth-health):0;
        return new Result(true,skill.name()+" activated.",heal);
    }
    public static double melee(Profile p,double healthFraction,long now){return active(p,Profile.Race.SAIYAN,now)&&healthFraction<=.30?1.15:1;}
    public static double incoming(Profile p,long now){return active(p,Profile.Race.MAJIN,now)?.80:1;}
    public static double energy(Profile p,long now){return active(p,Profile.Race.ANDROID,now)?1.20:1;}
    public static double kiCost(Profile p,long now){return active(p,Profile.Race.FRIEZA,now)?.75:1;}
}
