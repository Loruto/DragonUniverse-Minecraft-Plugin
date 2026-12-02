package com.kodari.dragonuniverse.form;
import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.ui.ProgressionView;
import org.junit.Test;
import static org.junit.Assert.*;

public class AdvancedFormsTest {
    private Profile ready(String id){
        var f=Forms.ALL.get(id);var p=new Profile();p.race=f.race();p.xp=(int)Stats.threshold(30);
        RaceProgression.setRank(p,3);p.mastery.put("base",100);p.mastery.put(f.previous(),100);p.mastery.put("final_form",100);p.mastery.put("super_saiyan",100);p.mastery.put("super_saiyan_2",100);
        return p;
    }
    @Test public void advancedFormsRequireEarnedRankLevelAndMastery(){
        for(String id:Forms.ADVANCED.keySet()){
            var p=ready(id);var f=Forms.ALL.get(id);var r=Forms.ADVANCED.get(id);
            assertTrue(id,Forms.unlock(p,id));
            RaceProgression.setRank(p,r.rank()-1);assertFalse(Forms.unlock(p,id));
            RaceProgression.setRank(p,r.rank());p.xp=(int)Stats.threshold(r.level()-1);assertFalse(Forms.unlock(p,id));
            p.xp=(int)Stats.threshold(r.level());p.mastery.put(f.previous(),f.mastery()-1);assertFalse(Forms.unlock(p,id));
            p.mastery.put(f.previous(),100);assertTrue(Forms.unlock(p,id));
            p.race=f.race()==Profile.Race.SAIYAN?Profile.Race.HUMAN:Profile.Race.SAIYAN;assertFalse(Forms.unlock(p,id));
        }
    }
    @Test public void priorFormsMustBeUnlockedEvenWithStoredMastery(){
        var p=ready("black_frieza");p.mastery.put("final_form",0);
        assertFalse(Forms.unlock(p,"black_frieza"));
        assertTrue(Forms.grant(p,"black_frieza"));assertTrue(Forms.unlock(p,"black_frieza"));
    }
    @Test public void independentPathsAndAndroidEnergyRemainIntact(){
        for(String id:Forms.ADVANCED.keySet()){
            var p=ready(id);p.form=id;p.kaioken=1;
            assertTrue(Kaioken.compatible(id));assertTrue(Forms.multiplier(p)>Forms.ALL.get(id).multiplier());
            p.mastery.put("instinct",30);assertTrue(Forms.unlock(p,"ultra_instinct"));
        }
        var p=ready("android_super");p.form="android_super";assertTrue(p.infiniteKi());assertTrue(p.spendKi(100000));
        assertFalse(Kaioken.compatible("ultra_instinct"));
    }
    @Test public void advancedNodesAndStaffGrantsFitBothMenus(){
        for(var race:Profile.Race.values()){
            var p=new Profile();p.race=race;
            var nodes=ProgressionView.nodes(p);
            for(String id:Forms.ADVANCED.keySet())if(Forms.ALL.get(id).race()==race)assertTrue(nodes.stream().anyMatch(n->n.id().equals(id)));
            p.grantedForms.addAll(Forms.ALL.keySet());
            nodes=ProgressionView.nodes(p);assertEquals(Forms.ALL.size()-1,nodes.size());
            assertEquals(nodes.size(),nodes.stream().map(ProgressionView.Node::slot).distinct().count());
        }
    }
}
