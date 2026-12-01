import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.form.*;
public class KaiokenTest {
 public static void main(String[] args){
  Profile p=new Profile();p.race=Profile.Race.SAIYAN;
  assert !Kaioken.unlocked(p,1);p.mastery.put("base",20);assert Kaioken.unlocked(p,1);assert !Kaioken.unlocked(p,2);
  assert Kaioken.canStart(p,1);p.kaioken=1;assert p.form.equals("base");assert Kaioken.skin(p).equals("kaioken");assert Forms.multiplier(p)==1.30;
  p.form="super_saiyan_blue";assert Math.abs(Forms.multiplier(p)-2.3*1.3)<1e-9;assert Kaioken.skin(p).equals("super_saiyan_blue");
  p.mastery.put("kaioken",100);double health=0,ki=0,stamina=0;int strain=0;
  for(int n:Kaioken.TIERS){assert Kaioken.unlocked(p,n);p.kaioken=n;assert Kaioken.healthDrain(p)>health;assert Kaioken.kiDrain(p)>ki;assert Kaioken.staminaDrain(p)>stamina;assert Kaioken.strainGain(p)>strain;health=Kaioken.healthDrain(p);ki=Kaioken.kiDrain(p);stamina=Kaioken.staminaDrain(p);strain=Kaioken.strainGain(p);}
  p.strain=80;assert Kaioken.healthDrain(p)>health;assert !Kaioken.canStart(p,1);p.strain=0;p.stamina=19;assert !Kaioken.canStart(p,1);p.stamina=100;p.ki=19;assert !Kaioken.canStart(p,1);p.ki=100;
  p.kaioken=0;assert Forms.multiplier(p)==2.3;assert Kaioken.healthDrain(p)==0;assert Kaioken.kiDrain(p)==0;
  p.form="ultra_instinct";assert !Kaioken.canStart(p,1);assert !Kaioken.compatible(p.form);assert Forms.multiplier(p)==2.65;
  p.reward(100000);p.mastery.put("base",100);assert !Forms.unlock(p,"ultra_instinct");p.mastery.put("instinct",30);assert Forms.unlock(p,"ultra_instinct");
  p.form="base";p.mastery.put("kaioken",0);assert Forms.unlock(p,"ultra_instinct");assert !Kaioken.unlocked(p,20);assert !Kaioken.unlocked(p,4);
  System.out.println("Independent paths, stacking, tier progression, strain and skin selection passed");
 }
}
