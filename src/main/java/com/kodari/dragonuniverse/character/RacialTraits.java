package com.kodari.dragonuniverse.character;

public final class RacialTraits {
    private RacialTraits() {}
    public static double melee(Profile p, double healthFraction) {
        return p.race == Profile.Race.SAIYAN && healthFraction <= .30 ? 1.18+.04*RaceProgression.effectiveRank(p) : 1;
    }
    public static double kiCost(Profile p) { return p.race == Profile.Race.FRIEZA ? .85-.03*RaceProgression.effectiveRank(p) : 1; }
    public static double incoming(Profile p) { return p.race == Profile.Race.MAJIN ? .90-.02*RaceProgression.effectiveRank(p) : 1; }
    public static double passiveKi(Profile p) { return 1; }
    public static int mastery(Profile p, int amount) { return p.race == Profile.Race.HUMAN && amount>0 ? amount + 1 + RaceProgression.effectiveRank(p) : amount; }
    public static double staminaRecovery(Profile p) { return p.race==Profile.Race.ANDROID?1+.08*RaceProgression.effectiveRank(p):1; }
    public static double regeneration(Profile p) { return !regenerates(p)?0:switch(RaceProgression.effectiveRank(p)){case 1->.40;case 2->.55;case 3->.75;default->.25;}; }
    public static boolean regenerates(Profile p) { return p.race == Profile.Race.NAMEKIAN; }
}
