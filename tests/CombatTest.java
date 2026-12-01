import com.kodari.dragonuniverse.combat.CombatMath;
public class CombatTest {
 public static void main(String[] args){
  assert CombatMath.chargeMultiplier(0,20)==1;
  assert CombatMath.chargeMultiplier(20,20)==1.8;
  assert CombatMath.chargeMultiplier(60,20)==1.8;
  assert CombatMath.chargeMultiplier(-5,20)==1;
  assert Math.abs(CombatMath.clashRemainder(100,50)-57.5)<1e-9;
  assert CombatMath.tied(100,90);
  assert !CombatMath.tied(100,89);
  assert Math.abs(CombatMath.closestTime(-4,0,0,8,0,0)-.5)<1e-9;
  assert CombatMath.closestTime(4,0,0,8,0,0)==0;
  assert CombatMath.closestTime(-4,0,0,2,0,0)==1;
  assert CombatMath.closestTime(1,0,0,0,0,0)==0;
  System.out.println("Combat math assertions passed");
 }
}
