package com.kodari.dragonuniverse.form;

import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.ui.ProgressionView;
import org.junit.Test;
import static org.junit.Assert.*;

public class SpecialFormsTest {
    private Profile saiyan(){
        var p=new Profile();p.race=Profile.Race.SAIYAN;p.xp=(int)Stats.threshold(30);
        RaceProgression.setRank(p,3);
        for(String id:java.util.List.of("base","super_saiyan","super_saiyan_2","super_saiyan_3"))p.mastery.put(id,100);
        return p;
    }
    @Test public void specialSaiyanFormsDoNotChangeOrDependOnPath(){
        for(var path:Profile.SaiyanPath.values()){
            var p=saiyan();p.saiyanPath=path;
            for(String id:java.util.List.of("great_ape","legendary_super_saiyan","ultra_ego")){
                assertTrue(id,Forms.unlock(p,id));assertTrue(Kaioken.compatible(id));
            }
            assertEquals(path,p.saiyanPath);
            p.race=Profile.Race.HUMAN;assertFalse(Forms.unlock(p,"great_ape"));assertFalse(Forms.unlock(p,"ultra_ego"));
        }
    }
    @Test public void signIsIndependentAndFullInstinctRequirementsUnchanged(){
        for(var race:Profile.Race.values()){
            var p=new Profile();p.race=race;p.xp=(int)Stats.threshold(12);p.mastery.put("base",60);p.mastery.put("instinct",15);
            assertTrue(Forms.unlock(p,"ultra_instinct_sign"));assertFalse(Forms.unlock(p,"ultra_instinct"));
            p.form="ultra_instinct_sign";assertEquals(.15,Forms.dodgeChance(p),1e-8);
            p.mastery.put(p.form,100);assertEquals(.35,Forms.dodgeChance(p),1e-8);
            assertFalse(Kaioken.compatible(p.form));
            p.xp=(int)Stats.threshold(20);p.mastery.put("base",100);p.mastery.put("instinct",30);
            assertTrue(Forms.unlock(p,"ultra_instinct"));
            p.form="ultra_instinct";assertEquals(.30,Forms.dodgeChance(p),1e-8);assertFalse(Kaioken.compatible(p.form));
        }
    }
    @Test public void lunarTimingAndScaleAreBounded(){
        assertTrue(Forms.lunarNight(13000,13000));
        assertFalse(Forms.lunarNight(24000+13000,13000));
        assertTrue(Forms.lunarNight(8*24000+20000,20000));
        assertFalse(Forms.lunarNight(23000,23000));
        assertEquals(1.8,Forms.size("great_ape"),0);
        assertEquals(1,Forms.size("base"),0);
        var p=saiyan();p.form="ultra_ego";assertEquals(1.1,Forms.incoming(p),0);
    }
    @Test public void allFormsFitEveryRaceWithStaffGrants(){
        for(var race:Profile.Race.values()){
            var p=new Profile();p.race=race;p.grantedForms.addAll(Forms.ALL.keySet());
            var nodes=ProgressionView.nodes(p);assertEquals(Forms.ALL.size()-1,nodes.size());
            assertEquals(nodes.size(),nodes.stream().map(ProgressionView.Node::slot).distinct().count());
            assertTrue(nodes.stream().anyMatch(n->n.id().equals("ultra_instinct_sign")));
        }
    }
}
