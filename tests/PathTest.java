import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.form.*;
public class PathTest {
 static Profile ready(){Profile p=new Profile();p.race=Profile.Race.SAIYAN;p.mastery.put("base",100);p.mastery.put("super_saiyan_3",100);p.mastery.put("instinct",30);p.reward(100000);return p;}
 public static void main(String[] args){
  Profile p=ready();assert Forms.choose(p,"super_saiyan_4");assert Forms.unlock(p,"super_saiyan_4");assert !Forms.choose(p,"super_saiyan_god");p.mastery.put("super_saiyan_god",100);assert !Forms.unlock(p,"super_saiyan_blue");assert !Forms.grant(p,"super_saiyan_god");assert !Forms.grant(p,"super_saiyan_blue");assert Forms.unlock(p,"ultra_instinct")&&Kaioken.unlocked(p,1);p.grantedForms.add("super_saiyan_god");assert !Forms.unlock(p,"super_saiyan_god");
  Profile d=ready();assert Forms.choose(d,"super_saiyan_god");assert !Forms.unlock(d,"super_saiyan_blue");d.mastery.put("super_saiyan_god",100);assert Forms.unlock(d,"super_saiyan_blue");assert !Forms.grant(d,"super_saiyan_4");assert Forms.unlock(d,"ultra_instinct")&&Kaioken.unlocked(d,1);
  Profile a=new Profile();a.race=Profile.Race.SAIYAN;assert Forms.grant(a,"super_saiyan_blue");assert Forms.unlock(a,"super_saiyan_blue");assert !Forms.grant(a,"super_saiyan_4");a.grantedForms.clear();assert a.saiyanPath==Profile.SaiyanPath.DIVINE;
  Profile old=ready();old.mastery.put("super_saiyan_4",20);Forms.migratePath(old);assert old.saiyanPath==Profile.SaiyanPath.PRIMAL;Profile both=ready();both.mastery.put("super_saiyan_4",100);both.mastery.put("super_saiyan_blue",1);Forms.migratePath(both);assert both.saiyanPath==Profile.SaiyanPath.DIVINE;assert !Forms.unlock(both,"super_saiyan_4");
  Profile no=new Profile();no.race=Profile.Race.HUMAN;no.mastery.put("super_saiyan_3",100);assert !Forms.choose(no,"super_saiyan_4");assert !Forms.choose(ready(),"super_saiyan_blue");
  System.out.println("Exclusive Saiyan paths, grants, migration and independent unlocks passed");
 }
}
