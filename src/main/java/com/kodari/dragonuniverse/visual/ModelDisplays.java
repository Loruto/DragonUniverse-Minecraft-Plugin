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
 /** Determine viewers once per cosmetic owner, not once for every model. */
 static Set<UUID> eligibleViewers(DragonUniversePlugin plugin, Location origin, Player owner) {
  Set<UUID> next = new HashSet<>();
  boolean selfCosmetics = plugin.getConfig().getBoolean("visual.self-cosmetics", true);
  UUID ownerId = owner == null ? null : owner.getUniqueId();
  for (Player viewer : origin.getWorld().getPlayers()) {
   UUID viewerId = viewer.getUniqueId();
   if (!plugin.hasPack(viewer) || viewer.getLocation().distanceSquared(origin) > 2304) continue;
   if (ownerId != null) {
    // Self visibility is explicit, rather than dependent on canSee(self).
    if (ownerId.equals(viewerId)) {
     if (!selfCosmetics) continue;
    } else if (!viewer.canSee(owner)) continue;
   }
   next.add(viewerId);
  }
  return next;
 }
 private void visibility(ItemDisplay display, Set<UUID> next) {
  Set<UUID> old = visible.getOrDefault(display.getUniqueId(), Set.of());
  for (UUID id : next) if (!old.contains(id)) {
   Player viewer = Bukkit.getPlayer(id);
   if (viewer != null) viewer.showEntity(plugin, display);
  }
  for (UUID id : old) if (!next.contains(id)) {
   Player viewer = Bukkit.getPlayer(id);
   if (viewer != null) viewer.hideEntity(plugin, display);
  }
  visible.put(display.getUniqueId(), new HashSet<>(next));
 }
 private void visibility(ItemDisplay display, Player owner) {
  visibility(display, eligibleViewers(plugin, display.getLocation(), owner));
 }
 /** Explicit show/hide grants belong to a client session, not a persistent UUID. */
 public void forgetViewer(Player viewer) {
  UUID id = viewer.getUniqueId();
  for (var entry : visible.entrySet()) if (entry.getValue().remove(id)) {
   Entity display = Bukkit.getEntity(entry.getKey());
   if (display != null) viewer.hideEntity(plugin, display);
  }
 }
 static double angleDistance(float a, float b) {
  return Math.abs(Math.IEEEremainder((double) a - b, 360.0));
 }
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
   String legacy=FormCosmetics.head(profile.form,false),advanced=FormCosmetics.head(profile.form,true);
   if(!legacy.isEmpty())wanted.add(legacy);if(!advanced.isEmpty())wanted.add(advanced);
   if(plugin.adventures().wearsScouter(p))wanted.add("scouter");if(plugin.fusions().label(p).startsWith("POTARA"))wanted.add("potara_worn");
   if(wanted.isEmpty()){clear(p);continue;}
   UUID ownerId = p.getUniqueId();
   var parts = cosmetics.get(ownerId);
   boolean scan = frame % 3 == 0;
   // An owner with no interested viewers does not need any display entities.
   if (parts == null && !scan) continue;
   if (parts != null) {
    boolean removed=parts.entrySet().removeIf(e -> {
     if (!wanted.contains(e.getKey()) || !e.getValue().isValid() || e.getValue().getWorld() != p.getWorld()) {
      remove(e.getValue());
      return true;
     }
     return false;
    });
    scan |= removed;
   }
   float scale=FormCosmetics.scale(profile.form);
   Location head = p.getEyeLocation().subtract(0, .12*com.kodari.dragonuniverse.form.Forms.size(profile.form), 0);
   if(!p.getWorld().isChunkLoaded(head.getBlockX()>>4,head.getBlockZ()>>4)){clear(p);continue;}
   Set<UUID> viewers = scan ? eligibleViewers(plugin, head, p) : null;
   if (viewers != null && viewers.isEmpty()) {
    clear(p);
    continue;
   }
   Set<UUID> modernViewers=null,legacyViewers=null;
   if(viewers!=null&&!legacy.equals(advanced)){
    modernViewers=new HashSet<>();legacyViewers=new HashSet<>();
    for(UUID id:viewers){Player viewer=Bukkit.getPlayer(id);if(viewer!=null&&plugin.hasAdvancedCosmeticPack(viewer))modernViewers.add(id);else legacyViewers.add(id);}
   }
   if(parts==null)parts=cosmetics.computeIfAbsent(ownerId,k->new HashMap<>());
   for(String model:wanted){
    Set<UUID> audience=viewers;
    if(modernViewers!=null){if(model.equals(advanced))audience=modernViewers;else if(model.equals(legacy))audience=legacyViewers;}
    if(audience!=null&&audience.isEmpty()){ItemDisplay unused=parts.remove(model);if(unused!=null)remove(unused);continue;}
    ItemDisplay display=parts.get(model);
    if(display==null){if(audience==null)continue;display=create(head,model,scale);parts.put(model,display);}
    if(Math.abs(display.getTransformation().getScale().x()-scale)>.001f)
     display.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(scale),new Quaternionf()));
    Location current = display.getLocation();
    if (current.distanceSquared(head) > .0004
        || angleDistance(current.getYaw(), head.getYaw()) > 2
        || angleDistance(current.getPitch(), head.getPitch()) > 2) display.teleport(head);
    if(audience!=null)visibility(display,audience);
   }
   if(parts.isEmpty())cosmetics.remove(ownerId);
  }
  for(var it=scenes.iterator();it.hasNext();){Scene s=it.next();int t=++s.age[0];World w=s.origin.getWorld();if(t>50||!w.isChunkLoaded(s.origin.getBlockX()>>4,s.origin.getBlockZ()>>4)){s.parts.forEach(this::remove);it.remove();continue;}
   for(int i=0;i<s.parts.size();i++){ItemDisplay d=s.parts.get(i);if(!d.isValid())continue;Location a=point(s.origin,t*2,i),b=point(s.origin,t*2,i+1);a.setDirection(a.toVector().subtract(b.toVector()));d.teleport(a);if(!visible.containsKey(d.getUniqueId())||frame%3==0)visibility(d,(Player)null);}
   if(t%3==0)w.spawnParticle(Particle.END_ROD,point(s.origin,t*2,0),12,.45,.45,.45,.03);
  }
 }
 private Location point(Location base,int t,int i){double rise=Math.min(1,t/25.0),angle=t*.035-i*.38;return base.clone().add(Math.cos(angle)*2.8*rise,1+rise*(6.8-i*.44)+Math.sin(angle*2)*.3,Math.sin(angle)*2.8*rise);}
 public void shenron(Location at){if(!plugin.getConfig().getBoolean("visual.shenron-model",true)||scenes.size()>=2||scenes.stream().anyMatch(s->s.origin.getWorld()==at.getWorld()&&s.origin.distanceSquared(at)<256))return;
  List<ItemDisplay> parts=new ArrayList<>();try{for(int i=0;i<13;i++)parts.add(create(point(at,1,i),i==0?"dragon_head":i==12?"dragon_tail":"dragon_body",i==0?1.8f:i==12?1.05f:1.35f));scenes.add(new Scene(at.clone(),parts,new int[]{0}));}catch(RuntimeException ex){parts.forEach(this::remove);plugin.getLogger().warning("Dragon display failed: "+ex.getMessage());}}
 public void shutdown(){cosmetics.values().forEach(m->m.values().forEach(this::remove));cosmetics.clear();scenes.forEach(s->s.parts.forEach(this::remove));scenes.clear();}
}
