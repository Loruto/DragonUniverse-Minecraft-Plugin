package com.kodari.dragonuniverse.fusion;
public final class FusionMath {
 private FusionMath(){}
 public enum Method { DANCE, POTARA }
 public static double multiplier(Method m){return m==Method.POTARA?1.35:1.15;}
 public static double combined(double a,double b,Method m){return (a+b+2)*multiplier(m);}
 public static double fraction(double current,double maximum){return Math.max(0,Math.min(1,current/Math.max(1,maximum)));}
 public static final int DURATION_TICKS=20*60*5;
 public static final int COOLDOWN_TICKS=20*60*3;
}
