import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.fusion.FusionMath;
import java.util.EnumMap;
public class FusionTest {
 public static void main(String[] args){
  Profile a=new Profile(),b=new Profile();a.stats.put(Profile.Stat.STRENGTH,30);b.stats.put(Profile.Stat.STRENGTH,40);a.stats.put(Profile.Stat.VITALITY,20);b.stats.put(Profile.Stat.VITALITY,25);
  double normal=Stats.melee(a),normalHealth=Stats.healthBonus(a);a.fusionPartner=new EnumMap<>(b.stats);a.fusionMethod=FusionMath.Method.DANCE;
  double dance=Stats.melee(a),danceHealth=Stats.healthBonus(a);assert dance>normal;assert danceHealth>normalHealth;assert a.stat(Profile.Stat.STRENGTH)==30;assert b.stat(Profile.Stat.STRENGTH)==40;
  a.fusionMethod=FusionMath.Method.POTARA;assert Stats.melee(a)>dance;assert Stats.healthBonus(a)>danceHealth;
  a.fusionPartner=null;a.fusionMethod=null;assert Stats.melee(a)==normal;assert Stats.healthBonus(a)==normalHealth;assert FusionMath.fraction(80,100)==.8;assert FusionMath.fraction(-5,100)==0;assert FusionMath.fraction(150,100)==1;
  a.zenkai=5;assert Math.abs(Stats.melee(a)/normal-1.1)<1e-8;
  System.out.println("FusionTest passed");
 }
}
