import com.kodari.dragonuniverse.world.*;
import com.kodari.dragonuniverse.fusion.FusionMath;
import java.util.*;
public class MultiplayerRulesTest {
 public static void main(String[] args) {
  UUID a=new UUID(0,1),b=new UUID(0,2),c=new UUID(0,3),d=new UUID(0,4);
  assert CombatIsolation.permits(a,null,b,null);
  assert CombatIsolation.permits(a,b,b,a);
  assert CombatIsolation.permits(b,a,a,b);
  assert !CombatIsolation.permits(a,b,c,null);
  assert !CombatIsolation.permits(c,null,a,b);
  assert !CombatIsolation.permits(a,b,c,d);
  assert !CombatIsolation.permits(a,b,b,null);
  assert !CombatIsolation.permits(a,null,a,null);
  var rng=new Random(263);
  int rounds=0;
  for(int n=2;n<=16;n++)for(int trial=0;trial<100;trial++){
   var list=new ArrayList<Integer>();for(int i=0;i<n;i++)list.add(i);Collections.shuffle(list,rng);
   var bracket=new Bracket<>(list);var lost=new HashSet<Integer>();int matches=0;
   for(var match=bracket.nextMatch();match!=null;match=bracket.nextMatch()){
    assert !match.a().equals(match.b());assert !lost.contains(match.a())&&!lost.contains(match.b());
    assert bracket.nextMatch().equals(match);
    Integer win=rng.nextBoolean()?match.a():match.b();lost.add(win.equals(match.a())?match.b():match.a());bracket.resolve(win);matches++;
   }
   assert bracket.finished();assert matches==n-1;assert lost.size()==n-1;assert !lost.contains(bracket.champion());rounds++;
  }
  for(int i=0;i<10000;i++){double max=1+rng.nextDouble()*1000;double current=rng.nextDouble()*2000-100;double fraction=FusionMath.fraction(current,max);assert fraction>=0&&fraction<=1;}
  System.out.println("MultiplayerRulesTest passed: 1,500 randomized brackets; 10,000 fusion fraction checks; combat isolation rules");
 }
}
