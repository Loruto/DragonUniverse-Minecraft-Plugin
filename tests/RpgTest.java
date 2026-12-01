import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.rpg.RpgRules;
import com.kodari.dragonuniverse.combat.TechniqueProgression;
import java.util.Random;
public class RpgTest {
 public static void main(String[] args){
  Profile a=new Profile(),b=new Profile();a.race=Profile.Race.SAIYAN;b.race=Profile.Race.HUMAN;
  assert !RpgRules.create(a,"?",new Random(1));assert RpgRules.create(a,"Goku Test",new Random(1));assert !RpgRules.create(a,"Reroll",new Random(2));assert b.trait.isEmpty();
  assert !RpgRules.ready(a);a.xp=1000000;for(var s:RpgRules.STAGES){assert !RpgRules.complete(a,s.id());for(int i=0;i<100;i++)RpgRules.kill(a);assert a.campaignKills==s.kills();assert !RpgRules.complete(a,"wrong");assert RpgRules.complete(a,s.id());assert !RpgRules.complete(a,s.id());assert b.campaignStage==0;}assert RpgRules.stage(a)==null;
  for(int n=0;n<10;n++)assert RpgRules.train(b,"meditation");assert !RpgRules.train(b,"meditation");assert b.stat(Profile.Stat.KI_CONTROL)==11;
  double old=Stats.melee(b);b.release=10;assert Stats.melee(b)<old;assert Math.abs(RpgRules.release(b)-.1)<1e-10;b.release=100;assert Stats.melee(b)==old;
  for(String id:new String[]{"dodonray","burningattack","hellzonegrenade","godbreaker","energybarrier","healing"}){assert !TechniqueProgression.unlocked(b,id);b.grantedTechniques.add(id);assert TechniqueProgression.unlocked(b,id);}
  assert RpgRules.clashBoost(100)==12;assert RpgRules.clashBoost(0)==1;assert RpgRules.xp(a,Integer.MAX_VALUE)>0;
  System.out.println("RpgTest passed: independent profiles, eight chapters, no duplicate unlock, training caps, suppression, techniques and clash boosts");
 }
}
