package com.kodari.dragonuniverse.character;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.*;
import org.bukkit.entity.Player;
import com.kodari.dragonuniverse.DragonUniversePlugin;
/** Namespaced modifiers avoid overwriting attributes owned by other plugins or equipment. */
public final class StatAttributes {
 private final NamespacedKey health,speed;
 public StatAttributes(DragonUniversePlugin plugin){health=new NamespacedKey(plugin,"vitality");speed=new NamespacedKey(plugin,"agility");}
 public void apply(Player player,Profile p){update(player.getAttribute(Attribute.MAX_HEALTH),health,p.race==null?0:Stats.healthBonus(p),AttributeModifier.Operation.ADD_NUMBER);update(player.getAttribute(Attribute.MOVEMENT_SPEED),speed,p.race==null?0:Stats.speedBonus(p),AttributeModifier.Operation.MULTIPLY_SCALAR_1);clamp(player);}
 public void movement(Player player,Profile p){update(player.getAttribute(Attribute.MOVEMENT_SPEED),speed,p.race==null?0:Stats.speedBonus(p),AttributeModifier.Operation.MULTIPLY_SCALAR_1);}
 public void clear(Player player){update(player.getAttribute(Attribute.MAX_HEALTH),health,0,AttributeModifier.Operation.ADD_NUMBER);update(player.getAttribute(Attribute.MOVEMENT_SPEED),speed,0,AttributeModifier.Operation.MULTIPLY_SCALAR_1);clamp(player);}
 private void clamp(Player p){if(!p.isDead()&&p.getHealth()>p.getMaxHealth())p.setHealth(p.getMaxHealth());}
 private static void update(AttributeInstance a,NamespacedKey key,double amount,AttributeModifier.Operation operation){if(a==null)return;var old=a.getModifiers().stream().filter(m->m.getKey().equals(key)).findFirst().orElse(null);if(old!=null&&old.getAmount()==amount)return;if(old!=null)a.removeModifier(old);if(amount!=0)a.addModifier(new AttributeModifier(key,amount,operation));}
}
