package com.kodari.dragonuniverse.combat;

/** Bounded visual-only geometry. Nothing here changes damage or collision. */
public final class EnergyVisualMath {
    private EnergyVisualMath() {}
    public record Scale(double x,double y,double z) {}
    public static double progress(long elapsed,int duration) {
        return Math.max(0,Math.min(1,elapsed/(double)Math.max(1,duration)));
    }
    public static double chargeScale(String id,double progress) {
        double p=Double.isFinite(progress)?Math.max(0,Math.min(1,progress)):0;
        double max=switch(id){case "spiritbomb"->7.0;case "bigbangattack","hellzonegrenade"->1.5;case "destructodisc"->1.35;case "finalflash"->1.25;default->.85;};
        return .25+(max-.25)*Math.sqrt(p);
    }
    public static Scale projectile(String id,double power) {
        double safe=Double.isFinite(power)?Math.max(0,power):0;
        double boost=Math.max(.75,Math.min(1.5,Math.sqrt(safe/18)));
        double size=switch(id){case "spiritbomb"->6.0;case "bigbangattack","hellzonegrenade"->1.45;case "destructodisc"->1.25;case "kiblast"->.55;default->.95;};
        double x=size*boost;
        return new Scale(x,id.equals("destructodisc")?.75*boost:x,x);
    }
    public static double impactRadius(double power) {
        return Math.max(.65,Math.min(3,Math.sqrt(Double.isFinite(power)?Math.max(0,power):0)/2.8));
    }
}
