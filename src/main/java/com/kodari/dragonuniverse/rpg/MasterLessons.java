package com.kodari.dragonuniverse.rpg;

import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.character.LifeRules;
import com.kodari.dragonuniverse.combat.TechniqueProgression;
import java.util.*;

/** Legacy generalists remain compatible; specialists teach a curated syllabus at reduced cost. */
public final class MasterLessons {
    private MasterLessons(){}
    public enum School {
        GENERAL("Martial Arts Master","kiblast"),
        TURTLE("Turtle School Master","kiblast","kamehameha","destructodisc"),
        SAIYAN("Saiyan Combat Master","galickgun","bigbangattack","finalflash","burningattack"),
        NAMEKIAN("Namekian Arts Master","masenko","specialbeamcannon","hellzonegrenade","healing"),
        PRECISION("Precision Ki Master","deathbeam","dodonray"),
        DIVINE("Divine Arts Master","spiritbomb","godbreaker","energybarrier");
        private final String label;
        private final Set<String> techniques;
        School(String label,String... techniques){this.label=label;this.techniques=Set.of(techniques);}
        public String label(){return label;}
        public String id(){return name().toLowerCase(Locale.ROOT);}
        public List<String> syllabus(){return new TreeSet<>(this==GENERAL?TechniqueProgression.ALL.keySet():techniques).stream().toList();}
        public boolean teaches(String technique){return TechniqueProgression.ALL.containsKey(technique)&&(this==GENERAL||techniques.contains(technique));}
        public static School parse(String value){
            if(value==null)return null;
            try{return valueOf(value.toUpperCase(Locale.ROOT));}catch(IllegalArgumentException ex){return null;}
        }
        public static List<String> ids(){return Arrays.stream(values()).map(School::id).toList();}
    }
    public static int cost(School school,String technique){
        if(school==null||!school.teaches(technique))return -1;
        int normal=Math.max(5,TechniqueProgression.ALL.get(technique).level()*3);
        return school==School.GENERAL?normal:Math.max(5,(normal*3+3)/4);
    }
    public enum Result { LEARNED, WRONG_SCHOOL, INCOMPLETE_CHARACTER, ALREADY_KNOWN, LEVEL_REQUIRED, INSUFFICIENT_POINTS }
    public static Result check(Profile p,School school,String technique){
        if(school==null||!school.teaches(technique))return Result.WRONG_SCHOOL;
        if(!LifeRules.created(p))return Result.INCOMPLETE_CHARACTER;
        if(TechniqueProgression.unlocked(p,technique))return Result.ALREADY_KNOWN;
        if(p.level()<TechniqueProgression.ALL.get(technique).level())return Result.LEVEL_REQUIRED;
        if(p.trainingPoints<cost(school,technique))return Result.INSUFFICIENT_POINTS;
        return Result.LEARNED;
    }
    public static Result learn(Profile p,School school,String technique){
        var result=check(p,school,technique);
        if(result==Result.LEARNED){p.trainingPoints-=cost(school,technique);p.grantedTechniques.add(technique);}
        return result;
    }
}
