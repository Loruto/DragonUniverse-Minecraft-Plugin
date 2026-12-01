package com.kodari.dragonuniverse.combat;
import com.kodari.dragonuniverse.DragonUniversePlugin;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.util.Vector;
import java.util.*;

/** Permanent, bounded terrain impacts. Protection plugins may cancel each block event. */
public final class TerrainDamage {
 private final DragonUniversePlugin plugin;
 private int budget=24;
 private final Set<FallingBlock> debris=new HashSet<>();
 private static final Set<Material> SAFE=EnumSet.of(Material.DIRT,Material.GRASS_BLOCK,Material.COARSE_DIRT,Material.STONE,Material.COBBLESTONE,Material.SAND,Material.RED_SAND,Material.GRAVEL,Material.NETHERRACK,Material.DEEPSLATE,Material.TUFF);
 public TerrainDamage(DragonUniversePlugin plugin){this.plugin=plugin;}
 public void resetBudget(){budget=Math.max(0,Math.min(64,plugin.getConfig().getInt("terrain.max-per-tick",24)));debris.removeIf(e->!e.isValid());}
 public boolean enabled(World w){var c=plugin.getConfig();return c.getBoolean("terrain.enabled",true)&&(c.getBoolean("terrain.all-worlds",true)?!c.getStringList("terrain.excluded-worlds").contains(w.getName()):c.getStringList("terrain.worlds").contains(w.getName()));}
 public boolean impact(Player owner,Location center,String ability,double power){
  var w=center.getWorld();var c=plugin.getConfig();
  if(plugin.adventures().inDuel(owner)||budget<=0||!enabled(w)||(owner.getGameMode()!=GameMode.SURVIVAL&&owner.getGameMode()!=GameMode.CREATIVE)||!c.getBoolean("terrain.abilities."+ability,true))return false;
  int base=Math.max(0,Math.min(5,c.getInt("terrain.radius",2)));
  int radius=Math.min(5,Math.max(0,(int)Math.round(base*Math.sqrt(Math.max(0,power)/18.0))));
  int limit=Math.min(Math.max(0,Math.min(64,c.getInt("terrain.max-per-impact",24))),Math.max(1,(int)Math.ceil(power*.9)));
  Set<String> allowed=new HashSet<>(c.getStringList("terrain.materials"));
  Location arena=c.getLocation("adventure.arena-a");
  int ox=center.getBlockX(),oy=center.getBlockY(),oz=center.getBlockZ(),attempts=0;
  outer: for(int ring=0;ring<=radius;ring++)for(int x=-ring;x<=ring;x++)for(int y=-ring;y<=ring;y++)for(int z=-ring;z<=ring;z++){
   if(Math.max(Math.abs(x),Math.max(Math.abs(y),Math.abs(z)))!=ring||x*x+y*y+z*z>radius*radius)continue;
   if(attempts>=limit||budget<=0)break outer;
   int bx=ox+x,by=oy+y,bz=oz+z;if(by<w.getMinHeight()||by>=w.getMaxHeight()||!w.isChunkLoaded(bx>>4,bz>>4))continue;
   var b=w.getBlockAt(bx,by,bz);if(arena!=null&&arena.getWorld()==w&&arena.distanceSquared(b.getLocation())<=45*45)continue;if(!SAFE.contains(b.getType())||!allowed.contains(b.getType().name())||!w.getWorldBorder().isInside(b.getLocation().add(.5,.5,.5)))continue;
   attempts++;budget--;var data=b.getBlockData();var event=new BlockBreakEvent(b,owner);event.setDropItems(false);event.setExpToDrop(0);Bukkit.getPluginManager().callEvent(event);if(event.isCancelled()||!b.getBlockData().equals(data))continue;
   b.setType(Material.AIR,false);
   if(c.getBoolean("terrain.debris",true)&&attempts<=4&&debris.size()<Math.max(0,Math.min(32,c.getInt("terrain.debris-max",24)))){
    FallingBlock f=w.spawnFallingBlock(b.getLocation().add(.5,.1,.5),data);f.setDropItem(false);f.setCancelDrop(true);f.setHurtEntities(false);f.setVelocity(new Vector(x*.13,.35+Math.random()*.25,z*.13));debris.add(f);Bukkit.getScheduler().runTaskLater(plugin,()->{f.remove();debris.remove(f);},30);
   }
  }
  return center.getBlock().isPassable();
 }
 public void shutdown(){debris.forEach(Entity::remove);debris.clear();}
}
