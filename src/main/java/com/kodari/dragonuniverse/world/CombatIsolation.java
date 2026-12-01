package com.kodari.dragonuniverse.world;
import java.util.UUID;
/** A null opponent denotes ordinary world combat. A duel only interacts with its own opponent. */
public final class CombatIsolation {
 private CombatIsolation() {}
 public static boolean permits(UUID attacker, UUID attackerOpponent, UUID target, UUID targetOpponent) {
  if(attacker==null || target==null || attacker.equals(target)) return false;
  if(attackerOpponent==null && targetOpponent==null) return true;
  return target.equals(attackerOpponent) && attacker.equals(targetOpponent);
 }
}
