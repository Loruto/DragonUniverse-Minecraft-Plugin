package com.kodari.dragonuniverse.visual;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Set;

public class FormCosmeticsTest {
    @Test public void newFormsHaveUniqueModelsAndOldClientsKeepValidFallbacks(){
        var ids=Set.of("beast","legendary_super_saiyan","ultra_ego","ultra_instinct_sign","great_ape","orange_namekian","pure_majin","android_super","golden_frieza","black_frieza");
        var models=new java.util.HashSet<String>();
        for(String id:ids){String model=FormCosmetics.head(id,true);assertFalse(model.isBlank());assertTrue(models.add(model));assertNotEquals(model,FormCosmetics.head(id,false));}
        assertEquals("silver_hair",FormCosmetics.head("beast",false));
        assertEquals("golden_hair",FormCosmetics.head("legendary_super_saiyan",false));
        assertEquals("",FormCosmetics.head("great_ape",false));
    }
    @Test public void existingFormModelsAndBaseAreUnchanged(){
        for(String id:Set.of("super_saiyan","super_saiyan_2","super_saiyan_3","super_saiyan_4","super_saiyan_god","super_saiyan_blue","ultra_instinct","base"))
            assertEquals(FormCosmetics.head(id,false),FormCosmetics.head(id,true));
        assertEquals("",FormCosmetics.head("base",true));
    }
    @Test public void apeAccessoryFollowsExistingFormScale(){
        assertEquals(.52f,FormCosmetics.scale("base"),.0001f);
        assertEquals(.52f*1.8f,FormCosmetics.scale("great_ape"),.0001f);
    }
    @Test public void packIdentityDoesNotAcceptOldHashForNewModels(){
        var old=new HostedPackRequest("3ffc02ead724877e8272ea9ecba6ba3eb9a5626a");
        old.acknowledge(old.id(),"SUCCESSFULLY_LOADED");
        assertFalse(old.loadedHash("ee970d187a228a3d8b0fb2fdab86760eadf00af9"));
        var latest=new HostedPackRequest("ee970d187a228a3d8b0fb2fdab86760eadf00af9");
        latest.acknowledge(latest.id(),"SUCCESSFULLY_LOADED");
        assertTrue(latest.loadedHash("ee970d187a228a3d8b0fb2fdab86760eadf00af9"));
    }
}
