package com.kodari.dragonuniverse.character;
import java.util.Locale;

/** Persistent life consumption. No profile deletion or inventory edits. */
public final class LifeRules {
    private LifeRules(){}
    public enum Mode { OFF, LIVES, PERMADEATH }
    public static Mode mode(String text){
        try{return Mode.valueOf(text.toUpperCase(Locale.ROOT));}
        catch(IllegalArgumentException|NullPointerException ex){return Mode.OFF;}
    }
    public static int limit(Mode mode,int configured){
        return mode==Mode.PERMADEATH?1:Math.max(1,Math.min(100,configured));
    }
    public static boolean created(Profile p){return p.race!=null&&!p.characterName.isBlank()&&!p.trait.isBlank();}
    public static int remaining(Profile p,Mode mode,int configured){
        return mode==Mode.OFF?Integer.MAX_VALUE:Math.max(0,limit(mode,configured)-Math.max(0,p.livesLost));
    }
    public static boolean eliminated(Profile p,Mode mode,int configured){
        return mode!=Mode.OFF&&created(p)&&remaining(p,mode,configured)==0;
    }
    public static boolean recordDeath(Profile p,Mode mode,int configured,boolean survival,boolean exempt){
        if(mode==Mode.OFF||!created(p)||!survival||exempt||eliminated(p,mode,configured))return false;
        p.livesLost=Math.min(100,Math.max(0,p.livesLost)+1);
        return true;
    }
    public static boolean setRemaining(Profile p,Mode mode,int configured,int remaining){
        if(!created(p)||mode==Mode.OFF||remaining<0||remaining>limit(mode,configured))return false;
        p.livesLost=limit(mode,configured)-remaining;
        return true;
    }
    public static boolean revive(Profile p){if(!created(p))return false;p.livesLost=0;return true;}
}
