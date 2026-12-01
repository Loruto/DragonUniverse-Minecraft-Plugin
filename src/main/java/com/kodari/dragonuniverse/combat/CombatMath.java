package com.kodari.dragonuniverse.combat;

/** Pure combat rules: no Bukkit dependency. */
public final class CombatMath {
    private CombatMath() {}
    public static double chargeMultiplier(int elapsed, int full) {
        return 1 + .8 * Math.max(0, Math.min(1, elapsed / (double)Math.max(1,full)));
    }
    public static double clashRemainder(double winner, double loser) {
        return Math.max(0, winner - loser * .85);
    }
    public static boolean tied(double a, double b) {
        return Math.abs(a-b) <= Math.max(a,b)*.1;
    }
    // Closest separation during a tick for two linearly moving objects.
    public static double closestTime(double x,double y,double z,double vx,double vy,double vz) {
        double vv=vx*vx+vy*vy+vz*vz;
        return vv<1e-12?0:Math.max(0,Math.min(1,-(x*vx+y*vy+z*vz)/vv));
    }
}
