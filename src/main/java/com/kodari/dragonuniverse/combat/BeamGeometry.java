package com.kodari.dragonuniverse.combat;

/** Geometry of existing energy models, independent of Bukkit and collision rules. */
public final class BeamGeometry {
    private BeamGeometry() {}
    // Source model z coordinates -12..16, relative to the item center at z=8.
    private static final double MIN_Z=-20.0/16.0, MAX_Z=8.0/16.0;
    public record Shape(double anchorDistance,double lengthScale,double width) {}
    public static Shape shape(double length,String technique,double power) {
        double safe=Double.isFinite(length)?Math.max(.05,Math.min(66,length)):.05;
        double scale=safe/(MAX_Z-MIN_Z);
        double width=switch(technique){
            case "deathbeam","dodonray" -> .35;
            case "specialbeamcannon" -> .65;
            case "finalflash","godbreaker" -> 1.3;
            default -> 1.0;
        };
        double finite=Double.isFinite(power)?Math.max(0,power):0;
        width*=Math.max(.75,Math.min(2.0,Math.sqrt(finite/18.0)));
        return new Shape(-MIN_Z*scale,scale,width);
    }
}
