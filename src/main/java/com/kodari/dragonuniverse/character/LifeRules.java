package com.kodari.dragonuniverse.character;

/** Only an actual death during explicitly enabled PD can trigger a wipe. */
public final class LifeRules {
    private LifeRules(){}
    public enum Mode { OFF, PERMADEATH }
    public static boolean created(Profile p){return p.race!=null&&!p.characterName.isBlank()&&!p.trait.isBlank();}
    public static boolean shouldWipe(Profile p,boolean enabled,boolean survival,boolean pending){
        return enabled&&survival&&!pending&&created(p);
    }
}
