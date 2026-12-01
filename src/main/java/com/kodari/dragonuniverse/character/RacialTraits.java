package com.kodari.dragonuniverse.character;

public final class RacialTraits {
    private RacialTraits() {}
    public static double melee(Profile p, double healthFraction) {
        return p.race == Profile.Race.SAIYAN && healthFraction <= .30 ? 1.18 : 1;
    }
    public static double kiCost(Profile p) { return p.race == Profile.Race.FRIEZA ? .85 : 1; }
    public static double incoming(Profile p) { return p.race == Profile.Race.MAJIN ? .90 : 1; }
    public static double passiveKi(Profile p) { return 1; }
    public static int mastery(Profile p, int amount) { return p.race == Profile.Race.HUMAN ? amount + 1 : amount; }
    public static boolean regenerates(Profile p) { return p.race == Profile.Race.NAMEKIAN; }
}
