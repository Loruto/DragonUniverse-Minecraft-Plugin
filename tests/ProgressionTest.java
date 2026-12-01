import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.form.Forms;
import com.kodari.dragonuniverse.combat.TechniqueProgression;
public class ProgressionTest {
 public static void main(String[] args){
  Profile p=new Profile();assert !TechniqueProgression.unlocked(p,"kiblast");p.race=Profile.Race.SAIYAN;
  assert TechniqueProgression.unlocked(p,"kiblast");assert !TechniqueProgression.unlocked(p,"kamehameha");p.reward(100);assert !TechniqueProgression.unlocked(p,"kamehameha");p.techniqueMastery.put("kiblast",5);assert TechniqueProgression.unlocked(p,"kamehameha");
  assert !TechniqueProgression.unlocked(p,"spiritbomb");p.grantedTechniques.add("spiritbomb");assert TechniqueProgression.unlocked(p,"spiritbomb");p.grantedTechniques.remove("spiritbomb");assert !TechniqueProgression.unlocked(p,"spiritbomb");
  assert !Forms.unlock(p,"super_saiyan");p.mastery.put("base",20);assert Forms.unlock(p,"super_saiyan");assert !Forms.unlock(p,"super_saiyan_2");p.mastery.put("super_saiyan",100);assert Forms.unlock(p,"super_saiyan_2");p.mastery.put("super_saiyan_2",100);assert Forms.unlock(p,"super_saiyan_3");p.mastery.put("super_saiyan_3",100);assert Forms.canChoose(p,"super_saiyan_4")&&Forms.canChoose(p,"super_saiyan_god");assert !Forms.unlock(p,"super_saiyan_4")&&!Forms.unlock(p,"super_saiyan_god");assert Forms.choose(p,"super_saiyan_god");assert Forms.unlock(p,"super_saiyan_god")&&!Forms.unlock(p,"super_saiyan_4");assert !Forms.choose(p,"super_saiyan_4");p.mastery.put("super_saiyan_god",100);assert Forms.unlock(p,"super_saiyan_blue");
  assert !Forms.unlock(p,"ultra_instinct");p.grantedForms.add("ultra_instinct");assert Forms.unlock(p,"ultra_instinct");p.grantedForms.remove("ultra_instinct");assert !Forms.unlock(p,"ultra_instinct");p.mastery.put("base",100);p.reward(100000);assert !Forms.unlock(p,"ultra_instinct");p.mastery.put("kaioken",100);assert !Forms.unlock(p,"ultra_instinct");p.mastery.put("instinct",30);assert Forms.unlock(p,"ultra_instinct");p.race=Profile.Race.HUMAN;assert !Forms.unlock(p,"super_saiyan");p.grantedForms.add("super_saiyan");assert Forms.unlock(p,"super_saiyan");assert !Forms.unlock(p,"unknown");assert !TechniqueProgression.unlocked(p,"unknown");
  System.out.println("Survival progression and administrator grants passed");
 }
}
