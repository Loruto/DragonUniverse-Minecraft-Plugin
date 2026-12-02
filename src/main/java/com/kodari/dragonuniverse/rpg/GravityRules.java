package com.kodari.dragonuniverse.rpg;

import java.util.Locale;

/** Simulated gravity: bounded physical modifiers, not literal 10x vanilla falling acceleration. */
public final class GravityRules {
 private GravityRules(){}
 public record Intensity(int tier,int g,double movement,double jump){}
 public static Intensity intensity(int tier){return switch(tier){
  case 1->new Intensity(1,2,.85,.85);
  case 2->new Intensity(2,5,.70,.65);
  case 3->new Intensity(3,10,.50,.45);
  default->null;
 };}
 public static int parse(String value){
  if(value==null)return 0;
  return switch(value.toLowerCase(Locale.ROOT)){case "1","2g"->1;case "2","5g"->2;case "3","10g"->3;default->0;};
 }
 public static int radius(int configured){return Math.max(4,Math.min(32,configured));}
 public static int maximum(int configured){return Math.max(1,Math.min(3,configured));}
 public static boolean allowed(int tier,int maximum){return intensity(tier)!=null&&tier<=maximum(maximum);}
 public static boolean inside(double distanceSquared,int radius){int r=radius(radius);return Double.isFinite(distanceSquared)&&distanceSquared>=0&&distanceSquared<=r*r;}
}
