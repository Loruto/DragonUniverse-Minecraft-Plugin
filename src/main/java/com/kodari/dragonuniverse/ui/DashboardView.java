package com.kodari.dragonuniverse.ui;

import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.character.Stats;
import com.kodari.dragonuniverse.character.RaceProgression;
import com.kodari.dragonuniverse.combat.TechniqueProgression;
import com.kodari.dragonuniverse.rpg.RpgRules;
import com.kodari.dragonuniverse.form.Forms;

/** Advisory objectives only: never grants rewards or alters character progression. */
public final class DashboardView {
    private DashboardView() {}
    public record Objective(String title, String detail) {}
    public static long knownTechniques(Profile profile) {
        return TechniqueProgression.ALL.keySet().stream()
                .filter(id -> TechniqueProgression.unlocked(profile,id)).count();
    }
    public static String campaignLabel(Profile profile) {
        var stage = RpgRules.stage(profile);
        return stage == null ? "Campaign complete" : stage.saga()+" — "+stage.boss();
    }
    public static Objective next(Profile p) {
        if(p.race==null || p.characterName.isBlank())
            return new Objective("Create your character","Use /createcharacter and /name.");
        if(p.trainingKills>=5)
            return new Objective("Claim your combat training","Visit Training to collect XP and training points.");
        if(p.points>0 && p.stats.values().stream().anyMatch(value->value<Stats.CAP))
            return new Objective("Spend attribute points",p.points+" available in Attributes.");
        if(Forms.canChoose(p,"super_saiyan_4") || Forms.canChoose(p,"super_saiyan_god"))
            return new Objective("Choose your Saiyan path","Review Primal or Divine in Transformations.");
        var tier=RaceProgression.next(p);
        if(RaceProgression.eligible(p,tier))return new Objective("Advance your race","Unlock "+tier.name()+" in /racial.");
        var stage = RpgRules.stage(p);
        if(stage==null)
            return new Objective("Continue your training","Master techniques and forms, or enter tournaments.");
        if(RpgRules.ready(p))
            return new Objective("Challenge "+stage.boss(),"Open Story campaign to begin.");
        if(p.campaignKills<stage.kills())
            return new Objective("Defeat hostile mobs",p.campaignKills+"/"+stage.kills()+" for "+stage.boss()+".");
        return new Objective("Reach level "+stage.level(),"Your current level is "+p.level()+".");
    }
}
