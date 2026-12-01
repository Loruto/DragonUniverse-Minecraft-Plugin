import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.form.Forms;
public class StatsTest {
 public static void main(String[] args){
  Profile p=new Profile();p.race=Profile.Race.SAIYAN;
  assert p.level()==1;assert p.power()==100;assert Stats.level(99)==1;assert Stats.level(100)==2;assert Stats.level(229)==2;assert Stats.level(230)==3;
  assert Stats.effective(25)==24;assert Math.abs(Stats.effective(60)-45)<1e-9;assert Math.abs(Stats.effective(100)-57)<1e-9;
  p.reward(230);assert p.points==11;assert p.level()==3;assert p.power()==100;assert p.spend(Profile.Stat.VITALITY,5)==5;assert Stats.healthBonus(p)==4;assert p.power()>100;
  p.spend(Profile.Stat.AGILITY,5);assert Stats.speedBonus(p)>0;assert Stats.dashSpeed(p)>1.7;assert p.spend(Profile.Stat.SPIRIT,5)==1;assert p.maxKi()==110;
  assert p.spend(Profile.Stat.SPIRIT,1)==0;assert p.spend(Profile.Stat.SPIRIT,-1)==0;
  p.grantPoints(999);assert p.spend(Profile.Stat.KI_CONTROL,1000)==99;assert Stats.kiEfficiency(p)<1;assert p.stat(Profile.Stat.KI_CONTROL)==100;
  p.spend(Profile.Stat.ENDURANCE,99);assert Stats.incoming(p)>=.7;assert p.maxStamina()>100;
  assert !Forms.unlock(p,"kaioken");p.mastery.put("base",100);assert Forms.unlock(p,"kaioken");assert !Forms.unlock(p,"ultra_instinct");p.reward(100000);assert !Forms.unlock(p,"ultra_instinct");p.mastery.put("instinct",30);assert Forms.unlock(p,"ultra_instinct");
  assert !Forms.unlock(p,"super_saiyan_4");p.mastery.put("super_saiyan_3",100);assert Forms.canChoose(p,"super_saiyan_4");assert Forms.choose(p,"super_saiyan_4");assert Forms.unlock(p,"super_saiyan_4");assert Forms.normalize("SSJ4").equals("super_saiyan_4");assert Forms.normalize("SSJBLUE").equals("super_saiyan_blue");
  p.race=Profile.Race.HUMAN;assert !Forms.unlock(p,"super_saiyan_4");assert Forms.unlock(p,"kaioken");assert Forms.unlock(p,"ultra_instinct");
  p.reward(Integer.MAX_VALUE);assert p.xp==Integer.MAX_VALUE;assert p.level()>20;assert Stats.xpIntoLevel(p.xp)>=0;assert Stats.xpIntoLevel(p.xp)<Stats.xpForNext(p.xp);p.grantPoints(Integer.MAX_VALUE);assert p.points==Integer.MAX_VALUE;
  System.out.println("Stats and transformation assertions passed");
 }
}
