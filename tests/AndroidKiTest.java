import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.form.*;
import com.kodari.dragonuniverse.fusion.FusionMath;
import java.util.EnumMap;
public class AndroidKiTest {
 public static void main(String[] args) {
  Profile a=new Profile();a.race=Profile.Race.ANDROID;a.ki=0;
  assert a.infiniteKi();assert a.hasKi(100000);assert a.spendKi(100000);assert a.ki==a.maxKi();
  for(int n=0;n<10000;n++){assert a.spendKi(n);a.tickKi(100000,0);assert a.ki==a.maxKi();}
  assert a.kiLabel().equals("∞");assert !a.spendKi(-1);assert !a.spendKi(Double.NaN);assert !a.spendKi(Double.POSITIVE_INFINITY);
  a.mastery.put("base",100);a.mastery.put("kaioken",100);a.ki=0;a.stamina=100;assert Kaioken.canStart(a,20);a.kaioken=20;
  assert Kaioken.kiDrain(a)==0;assert Kaioken.healthDrain(a)>0;assert Kaioken.staminaDrain(a)>0;assert Kaioken.strainGain(a)>0;
  a.stamina=0;assert !Kaioken.canStart(a,20);a.stamina=100;a.form="ultra_instinct";assert !Kaioken.canStart(a,20);
  Profile h=new Profile();h.race=Profile.Race.HUMAN;h.ki=30;assert !h.infiniteKi();assert !h.spendKi(31);assert h.ki==30;assert h.spendKi(20);assert h.ki==10;h.tickKi(20,0);assert h.ki==0;h.tickKi(0,2);assert h.ki==2;
  for(var method:FusionMath.Method.values()){
   a.fusionPartner=new EnumMap<>(h.stats);a.fusionPartnerRace=h.race;a.fusionMethod=method;a.ki=5;assert !a.infiniteKi();assert !a.spendKi(6);assert a.spendKi(5);assert a.ki==0;
   h.fusionPartner=new EnumMap<>(a.stats);h.fusionPartnerRace=a.race;h.fusionMethod=method;assert !h.infiniteKi();
   a.fusionPartnerRace=Profile.Race.ANDROID;assert a.infiniteKi();assert a.spendKi(10000);
   a.fusionPartner=null;a.fusionPartnerRace=null;a.fusionMethod=null;assert a.infiniteKi();
   h.fusionPartner=null;h.fusionPartnerRace=null;h.fusionMethod=null;
  }
  System.out.println("Android Ki, finite reserves, mixed fusion and Kaioken assertions passed");
 }
}
