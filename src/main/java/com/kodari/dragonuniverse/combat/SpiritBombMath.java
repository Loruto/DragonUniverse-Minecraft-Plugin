package com.kodari.dragonuniverse.combat;

/** Bounded ultimate-attack scaling, independent of world or resource pack state. */
public final class SpiritBombMath {
    private SpiritBombMath(){}
    public static double radius(double power){
        if(!Double.isFinite(power)||power<=0)return 0;
        return Math.max(3,Math.min(8,3+Math.sqrt(power/5)));
    }
    public static double falloff(double distance,double radius){
        if(!Double.isFinite(distance)||!Double.isFinite(radius)||distance<0||radius<=0||distance>=radius)return 0;
        return .85*(1-distance/radius);
    }
    public static int blockLimit(double power,int configured){
        if(!Double.isFinite(power)||power<=0)return 0;
        return (int)Math.min(Math.max(0,Math.min(384,configured)),Math.ceil(power*8));
    }
}
