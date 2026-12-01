package com.kodari.dragonuniverse.visual;
import com.kodari.dragonuniverse.DragonUniversePlugin;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.joml.Quaternionf;
import java.util.*;

/** Transient display entities; no equipment slots or inventory items are changed. */
public final class ModelDisplays {
 private final DragonUniversePlugin plugin;
 private final Map<UUID,Map<String,ItemDisplay>> cosmetics=new HashMap<>();
 private final List<Scene> scenes=new ArrayList<>();
 private long frame;
 private final Map<UUID,Set<UUID>> visible=new HashMap<>();
 private void remove(Entity e){visible.remove(e.getUniqueId());e.remove();}
 private record Scene(Location origin,List<ItemDisplay> parts,int[] age){}
 public ModelDisplays(DragonUniversePlugin plugin){this.plugin=plugin;}
 private ItemDisplay create(Location loc,String model,float scale){
  ItemStack item=new ItemStack(Material.PAPER);var meta=item.getItemMeta();meta.setItemModel(new NamespacedKey("dragonuniverse",model));item.setItemMeta(meta);
  return loc.getWorld().spawn(loc,ItemDisplay.class,d->{d.setPersistent(false);d.setInvulnerable(true);d.setGravity(false);d.setVisibleByDefault(false);d.setItemStack(item);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);d.setTeleportDuration(2);d.setViewRange(1.0f);d.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(scale),new Quaternionf()));});
 }
 private void visibility(ItemDisplay d,Player owner){Set<UUID> old=visible.computeIfAbsent(d.getUniqueId(),k->new HashSet<>());Set<UUID> next=new HashSet<>();for(Player viewer:d.getWorld().getPlayers()){boolean show=plugin.hasPack(viewer)&&viewer.getLocation().distanceSquared(d.getLocation())<=2304&&(owner==null||(viewer!=owner||plugin.getConfig().getBoolean("visual.self-cosmetics",true))&&viewer.canSee(owner));if(show){next.add(viewer.getUniqueId());if(!old.contains(viewer.getUniqueId()))viewer.showEntity(plugin,d);}}for(UUID id:old)if(!next.contains(id)){Player viewer=Bukkit.getPlayer(id);if(viewer!=null)viewer.hideEntity(plugin,d);}visible.put(d.getUniqueId(),next);}
 public String describe(Player owner) {
  Map<String, ItemDisplay> parts = cosmetics.get(owner.getUniqueId());
  if (parts == null || parts.isEmpty()) return "none";
  var entries = new ArrayList<String>();
  for (var entry : parts.entrySet()) {
   ItemDisplay display = entry.getValue();
   if (!display.isValid()) continue;
   Set<UUID> viewers = visible.getOrDefault(display.getUniqueId(), Set.of());
   entries.add(entry.getKey() + " (viewers=" + viewers.size()
       + ", self=" + viewers.contains(owner.getUniqueId()) + ")");
  }
  Collections.sort(entries);
  return entries.isEmpty() ? "none" : String.join(", ", entries);
 }
 public void clear(Player p){var parts=cosmetics.remove(p.getUniqueId());if(parts!=null)parts.values().forEach(this::remove);}
 public void tick(){
  frame++;
  for(Player p:Bukkit.getOnlinePlayers()){
   if(!plugin.getConfig().getBoolean("visual.cosmetics",true)||p.isDead()||p.getGameMode()==GameMode.SPECTATOR||plugin.fusions().legs(p)){clear(p);continue;}
   var profile=plugin.profile(p);Set<String> wanted=new HashSet<>();
   String hair=switch(profile.form){case "super_saiyan","super_saiyan_2"->"golden_hair";case "super_saiyan_3"->"long_hair";case "super_saiyan_4"->"primal_hair";case "super_saiyan_god"->"red_hair";case "super_saiyan_blue"->"blue_hair";case "ultra_instinct"->"silver_hair";default->"";};if(!hair.isEmpty())wanted.add(hair);
   if(plugin.adventures().wearsScouter(p))wanted.add("scouter");if(plugin.fusions().label(p).startsWith("POTARA"))wanted.add("potara_worn");
   if(wanted.isEmpty()){clear(p);continue;}
   var parts=cosmetics.computeIfAbsent(p.getUniqueId(),k->new HashMap<>());parts.entrySet().removeIf(e->{if(!wanted.contains(e.getKey())||!e.getValue().isValid()||e.getValue().getWorld()!=p.getWorld()){remove(e.getValue());return true;}return false;});
   Location head=p.getEyeLocation().subtract(0,.12,0); // center of the vanilla head, including sneak pose
   for(String model:wanted){ItemDisplay d=parts.computeIfAbsent(model,k->create(head,k,.52f));if(d.getLocation().distanceSquared(head)>.0004 || Math.abs(d.getLocation().getYaw()-head.getYaw())>2 || Math.abs(d.getLocation().getPitch()-head.getPitch())>2)d.teleport(head);if(!visible.containsKey(d.getUniqueId())||frame%3==0)visibility(d,p);}
   if(parts.isEmpty())cosmetics.remove(p.getUniqueId());
  }
  for(var it=scenes.iterator();it.hasNext();){Scene s=it.next();int t=++s.age[0];World w=s.origin.getWorld();if(t>50||!w.isChunkLoaded(s.origin.getBlockX()>>4,s.origin.getBlockZ()>>4)){s.parts.forEach(this::remove);it.remove();continue;}
   for(int i=0;i<s.parts.size();i++){ItemDisplay d=s.parts.get(i);if(!d.isValid())continue;Location a=point(s.origin,t*2,i),b=point(s.origin,t*2,i+1);a.setDirection(a.toVector().subtract(b.toVector()));d.teleport(a);if(!visible.containsKey(d.getUniqueId())||frame%3==0)visibility(d,null);}
   if(t%3==0)w.spawnParticle(Particle.END_ROD,point(s.origin,t*2,0),12,.45,.45,.45,.03);
  }
 }
 private Location point(Location base,int t,int i){double rise=Math.min(1,t/25.0),angle=t*.035-i*.38;return base.clone().add(Math.cos(angle)*2.8*rise,1+rise*(6.8-i*.44)+Math.sin(angle*2)*.3,Math.sin(angle)*2.8*rise);}
 public void shenron(Location at){if(!plugin.getConfig().getBoolean("visual.shenron-model",true)||scenes.size()>=2||scenes.stream().anyMatch(s->s.origin.getWorld()==at.getWorld()&&s.origin.distanceSquared(at)<256))return;
  List<ItemDisplay> parts=new ArrayList<>();try{for(int i=0;i<13;i++)parts.add(create(point(at,1,i),i==0?"dragon_head":i==12?"dragon_tail":"dragon_body",i==0?1.8f:i==12?1.05f:1.35f));scenes.add(new Scene(at.clone(),parts,new int[]{0}));}catch(RuntimeException ex){parts.forEach(this::remove);plugin.getLogger().warning("Dragon display failed: "+ex.getMessage());}}
 public void shutdown(){cosmetics.values().forEach(m->m.values().forEach(this::remove));cosmetics.clear();scenes.forEach(s->s.parts.forEach(this::remove));scenes.clear();}
}
