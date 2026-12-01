package com.kodari.dragonuniverse.ui;

import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.rpg.RpgRules;
import java.util.List;
import java.util.Random;

/** Character creation policy and UI metadata, independent of Bukkit. */
public final class CharacterCreation {
    private CharacterCreation() {}
    public record RaceCard(Profile.Race race, int slot, String label, String passive, String forms) {}
    public static final List<RaceCard> CARDS = List.of(
        new RaceCard(Profile.Race.SAIYAN, 11, "Saiyan", "+18% melee damage at 30% health or less", "Super Saiyan; choose SSJ4 or God / Blue"),
        new RaceCard(Profile.Race.HUMAN, 13, "Human", "+1 mastery per racial mastery gain", "Potential Unleashed"),
        new RaceCard(Profile.Race.NAMEKIAN, 15, "Namekian", "Natural regeneration", "Namekian Awakening"),
        new RaceCard(Profile.Race.MAJIN, 29, "Majin", "10% less incoming damage (racial modifier)", "Majin Awakening"),
        new RaceCard(Profile.Race.ANDROID, 31, "Android", "Infinite Ki; stamina and cooldowns still apply", "Android Overdrive"),
        new RaceCard(Profile.Race.FRIEZA, 33, "Frieza Race", "15% lower Ki costs (racial modifier)", "Final Form")
    );
    public static RaceCard card(Profile.Race race) {
        return CARDS.stream().filter(card -> card.race() == race).findFirst().orElseThrow();
    }
    public static boolean complete(Profile profile) { return !profile.trait.isEmpty(); }
    public static boolean canSelect(Profile profile, Profile.Race race) {
        return race != null && !complete(profile) && (profile.race == null || profile.race == race);
    }
    public static boolean finish(Profile profile, Profile.Race race, String name, Random random) {
        if (!canSelect(profile, race) || !RpgRules.validName(name)) return false;
        profile.race = race;
        return RpgRules.create(profile, name, random);
    }
}
