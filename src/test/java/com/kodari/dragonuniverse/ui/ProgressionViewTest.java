package com.kodari.dragonuniverse.ui;
import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.form.Forms;
import org.junit.Test;
import java.util.HashSet;
import static org.junit.Assert.*;

public class ProgressionViewTest {
    @Test public void saiyanPathsAreExclusiveButIndependentSkillsRemain() {
        var p=new Profile();p.race=Profile.Race.SAIYAN;
        assertEquals(ProgressionView.State.LOCKED,ProgressionView.state(p,"super_saiyan_4"));
        p.mastery.put("super_saiyan_3",100);
        assertEquals(ProgressionView.State.CHOICE,ProgressionView.state(p,"super_saiyan_4"));
        assertEquals(ProgressionView.State.CHOICE,ProgressionView.state(p,"super_saiyan_god"));
        assertTrue(Forms.choose(p,"super_saiyan_god"));
        assertEquals(ProgressionView.State.EXCLUDED,ProgressionView.state(p,"super_saiyan_4"));
        assertEquals(ProgressionView.State.UNLOCKED,ProgressionView.state(p,"super_saiyan_god"));
        assertNotEquals(ProgressionView.State.EXCLUDED,ProgressionView.state(p,"ultra_instinct"));
        p.mastery.put("base",100);
        assertEquals("UNLOCKED",ProgressionView.kaiokenStatus(p,1));
    }
    @Test public void everyRaceHasItsOwnFormAndUltraInstinct() {
        for(var race:Profile.Race.values()){
            var p=new Profile();p.race=race;
            var nodes=ProgressionView.nodes(p);
            assertTrue(nodes.stream().anyMatch(n->n.id().equals("ultra_instinct")));
            assertTrue(nodes.stream().anyMatch(n->Forms.ALL.get(n.id()).race()==race));
            var slots=new HashSet<Integer>();
            for(var n:nodes)assertTrue(slots.add(n.slot()));
        }
    }
    @Test public void staffGrantedAndForcedFormsRemainVisible() {
        var p=new Profile();p.race=Profile.Race.HUMAN;
        p.form="super_saiyan_3";p.grantedForms.add("android_overdrive");
        assertTrue(ProgressionView.nodes(p).stream().anyMatch(n->n.id().equals(p.form)));
        assertTrue(ProgressionView.nodes(p).stream().anyMatch(n->n.id().equals("android_overdrive")));
        assertEquals(ProgressionView.State.ACTIVE,ProgressionView.state(p,p.form));
    }
    @Test public void allPossibleFormsFitWithoutSlotCollisions() {
        for(var race:Profile.Race.values()){
            var p=new Profile();p.race=race;p.grantedForms.addAll(Forms.ALL.keySet());
            var slots=new HashSet<Integer>();
            for(var n:ProgressionView.nodes(p)){
                assertTrue(slots.add(n.slot()));
                assertFalse(java.util.Set.of(4,10,14,16,31,34,46,49).contains(n.slot()));
            }
            assertEquals(Forms.ALL.size()-1,slots.size());
        }
    }
    @Test public void masteryBarsClampAndKaiokenRespectsInstinct() {
        assertTrue(ProgressionView.bar(-5,100).endsWith("0/100"));
        assertTrue(ProgressionView.bar(150,100).endsWith("100/100"));
        var p=new Profile();p.race=Profile.Race.ANDROID;p.mastery.put("base",100);
        p.form="ultra_instinct";
        assertEquals("INCOMPATIBLE WITH ULTRA INSTINCT",ProgressionView.kaiokenStatus(p,1));
        assertEquals("LOCKED",ProgressionView.kaiokenStatus(p,20));
    }
}
