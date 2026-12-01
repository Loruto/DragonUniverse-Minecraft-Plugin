package com.kodari.dragonuniverse.character;
import com.kodari.dragonuniverse.data.ProfileStore;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import java.util.UUID;
import static org.junit.Assert.*;

public class RacialRankPersistenceTest {
    @Rule public TemporaryFolder folder=new TemporaryFolder();
    @Test public void existingAndUpdatedProfilesRoundTrip() throws Exception {
        var root=folder.newFolder();var id=UUID.randomUUID();
        var store=new ProfileStore(root);var p=store.get(id);
        p.race=Profile.Race.ANDROID;p.characterName="Test";p.xp=150;p.trainingPoints=20;
        store.save(id);
        var next=new ProfileStore(root);var old=next.get(id);
        assertEquals(0,RaceProgression.rank(old));
        RaceProgression.setRank(old,2);old.racialRanks.put(Profile.Race.HUMAN,1);
        next.save(id);
        var loaded=new ProfileStore(root).get(id);
        assertEquals(2,RaceProgression.rank(loaded));assertEquals(150,loaded.xp);assertEquals(20,loaded.trainingPoints);assertTrue(loaded.infiniteKi());
        loaded.race=Profile.Race.HUMAN;assertEquals(1,RaceProgression.rank(loaded));
    }
}
