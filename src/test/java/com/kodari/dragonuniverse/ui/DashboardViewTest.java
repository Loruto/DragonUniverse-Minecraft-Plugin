package com.kodari.dragonuniverse.ui;

import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.character.Stats;
import com.kodari.dragonuniverse.rpg.RpgRules;
import org.junit.Test;
import static org.junit.Assert.*;

public class DashboardViewTest {
    private Profile warrior() {
        var p=new Profile();p.race=Profile.Race.SAIYAN;p.characterName="Warrior";p.points=0;
        return p;
    }
    @Test public void onboardingAndTrainingArePrioritized() {
        var p=new Profile();
        assertEquals("Create your character",DashboardView.next(p).title());
        p=warrior();p.points=5;
        assertEquals("Spend attribute points",DashboardView.next(p).title());
        p.trainingKills=5;
        assertEquals("Claim your combat training",DashboardView.next(p).title());
    }
    @Test public void objectivesFollowCampaignRequirements() {
        var p=warrior();
        assertEquals("Defeat hostile mobs",DashboardView.next(p).title());
        p.campaignKills=5;
        assertEquals("Reach level 2",DashboardView.next(p).title());
        p.xp=(int)Stats.threshold(2);
        assertEquals("Challenge Raditz",DashboardView.next(p).title());
        p.campaignStage=RpgRules.STAGES.size();
        assertEquals("Continue your training",DashboardView.next(p).title());
        assertEquals("Campaign complete",DashboardView.campaignLabel(p));
    }
    @Test public void pathChoiceIsAdvisoryAndOnlyOfferedWhenEligible() {
        var p=warrior();p.mastery.put("super_saiyan_3",100);
        assertEquals("Choose your Saiyan path",DashboardView.next(p).title());
        assertEquals(Profile.SaiyanPath.NONE,p.saiyanPath);
        p.saiyanPath=Profile.SaiyanPath.PRIMAL;
        assertNotEquals("Choose your Saiyan path",DashboardView.next(p).title());
    }
    @Test public void knownTechniquesUsesExistingUnlockRules() {
        var p=warrior();assertEquals(1,DashboardView.knownTechniques(p));
        p.grantedTechniques.add("finalflash");
        assertEquals(2,DashboardView.knownTechniques(p));
        assertEquals(0,DashboardView.knownTechniques(new Profile()));
    }
}
