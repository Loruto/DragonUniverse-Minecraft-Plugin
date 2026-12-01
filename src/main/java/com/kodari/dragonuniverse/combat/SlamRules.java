package com.kodari.dragonuniverse.combat;

/** Finisher timing and geometry; no direct damage or movement authority here. */
public final class SlamRules {
    private SlamRules(){}
    public static final int ARM_TICKS=100, COOLDOWN_TICKS=120, MAX_FALL_TICKS=30;
    public static final int STAMINA=20, MAX_ACTIVE=16;
    public static boolean landed(boolean grounded,double startY,double y){
        double drop=startY-y;
        return grounded&&Double.isFinite(drop)&&drop>=.6&&drop<=24;
    }
    public static boolean withinFall(double distanceSquared){
        return Double.isFinite(distanceSquared)&&distanceSquared>=0&&distanceSquared<=24*24;
    }
    public static double power(double melee,double form){
        double raw=12*melee*form;
        return Double.isFinite(raw)?Math.max(1,Math.min(180,raw)):1;
    }
    public static double downwardVelocity(double power){
        double safe=Double.isFinite(power)?Math.max(0,power):0;
        return -Math.max(.9,Math.min(1.7,.9+safe/160));
    }
}
