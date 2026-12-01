import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.form.Forms;
public class CoreTest {
 public static void main(String[] args){
  Profile p=new Profile();p.race=Profile.Race.SAIYAN;assert RacialTraits.melee(p,.2)>1;assert !Forms.unlock(p,"super_saiyan");p.mastery.put("base",20);assert Forms.unlock(p,"super_saiyan");p.form="super_saiyan";assert Forms.multiplier(p)==1.4;assert p.spend(Profile.Stat.SPIRIT);assert p.maxKi()==110;p.reward(300);assert p.points==10;p.race=Profile.Race.HUMAN;assert RacialTraits.mastery(p,1)==2;p.race=Profile.Race.FRIEZA;assert RacialTraits.kiCost(p)==.85;p.race=Profile.Race.MAJIN;assert RacialTraits.incoming(p)==.90;p.race=Profile.Race.ANDROID;assert p.infiniteKi();p.race=Profile.Race.NAMEKIAN;assert RacialTraits.regenerates(p);System.out.println("Core assertions passed");
 }
}
