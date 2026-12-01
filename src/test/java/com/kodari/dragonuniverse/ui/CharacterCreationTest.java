package com.kodari.dragonuniverse.ui;

import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.rpg.RpgRules;
import org.junit.Test;
import java.util.Random;
import java.util.HashSet;
import static org.junit.Assert.*;

public class CharacterCreationTest {
    @Test public void allSixRacesHaveUniqueSlotsAndCards() {
        var races = new HashSet<Profile.Race>();
        var slots = new HashSet<Integer>();
        for (var card : CharacterCreation.CARDS) {
            assertTrue(races.add(card.race()));
            assertTrue(slots.add(card.slot()));
            assertSame(card, CharacterCreation.card(card.race()));
        }
        assertEquals(Profile.Race.values().length, races.size());
    }

    @Test public void invalidNameCannotCommitRaceOrRollTraits() {
        var p = new Profile();
        assertFalse(CharacterCreation.finish(p, Profile.Race.ANDROID, "!", new Random(1)));
        assertNull(p.race);
        assertTrue(p.trait.isEmpty());
    }

    @Test public void legacyRaceCannotBeChangedDuringNaming() {
        var p = new Profile();
        p.race = Profile.Race.HUMAN;
        assertFalse(CharacterCreation.canSelect(p, Profile.Race.SAIYAN));
        assertFalse(CharacterCreation.finish(p, Profile.Race.SAIYAN, "Warrior", new Random(1)));
        assertEquals(Profile.Race.HUMAN, p.race);
        assertTrue(CharacterCreation.finish(p, Profile.Race.HUMAN, "Warrior", new Random(1)));
    }

    @Test public void completedCharacterCannotRerollOrChangeRace() {
        var p = new Profile();
        assertTrue(CharacterCreation.finish(p, Profile.Race.ANDROID, "Warrior", new Random(1)));
        String trait = p.trait, flaw = p.flaw;
        assertTrue(RpgRules.TRAITS.contains(trait));
        assertTrue(RpgRules.FLAWS.contains(flaw));
        assertTrue(p.infiniteKi());
        assertFalse(CharacterCreation.finish(p, Profile.Race.HUMAN, "Other", new Random(2)));
        assertFalse(CharacterCreation.finish(p, Profile.Race.ANDROID, "Other", new Random(2)));
        assertEquals("Warrior", p.characterName);
        assertEquals(trait, p.trait);
        assertEquals(flaw, p.flaw);
    }
}
