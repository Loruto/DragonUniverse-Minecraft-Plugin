package com.kodari.dragonuniverse.combat;
import com.kodari.dragonuniverse.character.Profile;
import java.util.*;
public final class TechniqueProgression {
 public record Requirement(int level,String previous,int mastery){}
 public static final Map<String,Requirement> ALL=Map.ofEntries(
 Map.entry("kiblast",new Requirement(1,"",0)),Map.entry("kamehameha",new Requirement(2,"kiblast",5)),Map.entry("masenko",new Requirement(3,"kiblast",10)),Map.entry("galickgun",new Requirement(4,"kiblast",10)),Map.entry("deathbeam",new Requirement(5,"kiblast",15)),Map.entry("destructodisc",new Requirement(6,"kiblast",15)),Map.entry("specialbeamcannon",new Requirement(8,"kamehameha",15)),Map.entry("bigbangattack",new Requirement(10,"galickgun",15)),Map.entry("finalflash",new Requirement(12,"galickgun",25)),Map.entry("spiritbomb",new Requirement(15,"kamehameha",30)),Map.entry("dodonray",new Requirement(3,"kiblast",8)),Map.entry("burningattack",new Requirement(7,"masenko",15)),Map.entry("hellzonegrenade",new Requirement(11,"destructodisc",20)),Map.entry("godbreaker",new Requirement(23,"finalflash",35)),Map.entry("energybarrier",new Requirement(5,"kiblast",12)),Map.entry("healing",new Requirement(8,"masenko",15)));
 public static boolean unlocked(Profile p,String id){var r=ALL.get(id);return p.race!=null&&r!=null&&(p.grantedTechniques.contains(id)||(p.level()>=r.level()&&p.techniqueMastery.getOrDefault(r.previous(),0)>=r.mastery()));}
 public static String requirements(Profile p,String id){var r=ALL.get(id);if(r==null)return "Unknown technique";if(unlocked(p,id))return "Unlocked";return "Level "+p.level()+"/"+r.level()+(r.mastery()>0?" | "+r.previous()+" mastery "+p.techniqueMastery.getOrDefault(r.previous(),0)+"/"+r.mastery():"");}
}
