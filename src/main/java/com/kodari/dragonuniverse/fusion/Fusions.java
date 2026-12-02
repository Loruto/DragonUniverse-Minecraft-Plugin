package com.kodari.dragonuniverse.fusion;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.block.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Server-side shared-body prototype. All session state is confined to the main thread. */
public final class Fusions implements Listener,TabExecutor {
 private final DragonUniversePlugin plugin;
 private final NamespacedKey key;
 private record Invite(UUID from,FusionMath.Method method,long expires){}
 private record Dance(UUID a,UUID b,long expires,int held){}
 private static final class Session {
  final UUID arms,legs; final FusionMath.Method method; final long expires; final boolean armsCollision,legsCollision;
  Session(Player a,Player l,FusionMath.Method m,long expires){arms=a.getUniqueId();legs=l.getUniqueId();method=m;this.expires=expires;armsCollision=a.isCollidable();legsCollision=l.isCollidable();}
 }
 private final Map<UUID,Invite> invites=new HashMap<>();
 private final Map<UUID,Dance> dances=new HashMap<>();
 private final Map<UUID,Session> sessions=new HashMap<>();
 private final Map<UUID,Long> cooldowns=new HashMap<>();
 private final Set<UUID> internalTeleport=new HashSet<>();
 private long tick;
 public Fusions(DragonUniversePlugin plugin){this.plugin=plugin;key=new NamespacedKey(plugin,"potara");}
 public boolean active(Player p){return sessions.containsKey(p.getUniqueId());}
 public boolean legs(Player p){Session s=sessions.get(p.getUniqueId());return s!=null&&s.legs.equals(p.getUniqueId());}
 public boolean partners(Player a,Player b){Session s=sessions.get(a.getUniqueId());return s!=null&&s==sessions.get(b.getUniqueId());}
 public Player body(Player p){Session s=sessions.get(p.getUniqueId());return s==null?p:Bukkit.getPlayer(s.arms);}
 public String label(Player p){Session s=sessions.get(p.getUniqueId());return s==null?"":s.method+" | "+(legs(p)?"LEGS":"ARMS")+" | "+Math.max(0,(s.expires-tick+19)/20)+"s";}
 public ItemStack earring(){var i=new ItemStack(Material.PAPER);var m=i.getItemMeta();m.displayName(Component.text("Potara Earring"));m.setItemModel(new org.bukkit.NamespacedKey("dragonuniverse","potara"));m.getPersistentDataContainer().set(key,PersistentDataType.BYTE,(byte)1);i.setItemMeta(m);return i;}
 public void recipe(){var r=new ShapedRecipe(key,earring());r.shape(" G ","GEG"," N ");r.setIngredient('G',Material.GOLD_INGOT);r.setIngredient('E',Material.EMERALD);r.setIngredient('N',Material.GOLD_NUGGET);Bukkit.removeRecipe(key);Bukkit.addRecipe(r);}
 private int slot(Player p){for(int i=0;i<36;i++){var it=p.getInventory().getItem(i);if(it!=null&&it.hasItemMeta()&&it.getItemMeta().getPersistentDataContainer().has(key,PersistentDataType.BYTE))return i;}return -1;}
 private void consume(Player p,int slot){var i=p.getInventory().getItem(slot);if(i.getAmount()==1)p.getInventory().clear(slot);else i.setAmount(i.getAmount()-1);}
 private boolean ready(Player p){if(!plugin.getConfig().getBoolean("fusion.enabled",true)||p==null||!p.isOnline()||p.isDead()||p.getGameMode()!=GameMode.SURVIVAL||p.isFlying()||p.isInsideVehicle()||p.isGliding()||p.isSwimming()||active(p)||plugin.adventures().inDuel(p)||cooldowns.getOrDefault(p.getUniqueId(),0L)>tick)return false;var data=plugin.profile(p);return data.race!=null&&data.form.equals("base")&&data.kaioken==0&&data.strain<30&&p.getHealth()>0;}
 private boolean near(Player a,Player b,double distance){return a!=null&&b!=null&&a.getWorld()==b.getWorld()&&a.getLocation().distanceSquared(b.getLocation())<=distance*distance;}
 private boolean eligible(Player a,Player b){return a!=b&&ready(a)&&ready(b)&&near(a,b,3);}
 private boolean teleport(Player p,Location target){internalTeleport.add(p.getUniqueId());try{return p.teleport(target,PlayerTeleportEvent.TeleportCause.PLUGIN);}finally{internalTeleport.remove(p.getUniqueId());}}
 private void clearPending(UUID id){
  invites.entrySet().removeIf(e->e.getKey().equals(id)||e.getValue().from.equals(id));
  Dance d=dances.remove(id);if(d!=null){dances.remove(d.a,d);dances.remove(d.b,d);}
 }
 private void start(Player a,Player b,FusionMath.Method method){
  if(!eligible(a,b)){if(a!=null)a.sendMessage("Fusion cancelled: both must be nearby, in base form, survival, and off cooldown.");if(b!=null)b.sendMessage("Fusion cancelled.");return;}
  int sa=slot(a),sb=slot(b);if(method==FusionMath.Method.POTARA&&(sa<0||sb<0)){a.sendMessage("Each player needs a crafted Potara Earring.");b.sendMessage("Each player needs a crafted Potara Earring.");return;}
  Player arms=ThreadLocalRandom.current().nextBoolean()?a:b, legs=arms==a?b:a;
  if(!teleport(legs,arms.getLocation())){a.sendMessage("Fusion location blocked.");b.sendMessage("Fusion location blocked.");return;}
  if(method==FusionMath.Method.POTARA){consume(a,sa);consume(b,sb);}
  a.closeInventory();b.closeInventory();plugin.prepareFusion(a);plugin.prepareFusion(b);
  var ap=plugin.profile(arms);var lp=plugin.profile(legs);double hp=FusionMath.fraction(arms.getHealth(),arms.getMaxHealth()),ki=ap.infiniteKi()?1:FusionMath.fraction(ap.ki,ap.maxKi()),sta=FusionMath.fraction(ap.stamina,ap.maxStamina());
  double sharedHP=Math.min(hp,FusionMath.fraction(legs.getHealth(),legs.getMaxHealth()));double sharedKi=Math.min(ki,lp.infiniteKi()?1:FusionMath.fraction(lp.ki,lp.maxKi()));double sharedSta=Math.min(sta,FusionMath.fraction(lp.stamina,lp.maxStamina()));
  clearPending(a.getUniqueId());clearPending(b.getUniqueId());Session s=new Session(arms,legs,method,tick+FusionMath.DURATION_TICKS);sessions.put(s.arms,s);sessions.put(s.legs,s);
  ap.fusionPartnerRace=lp.race;ap.fusionPartner=new EnumMap<>(lp.stats);ap.fusionMethod=method;plugin.applyAttributes(arms);plugin.applyMovement(legs,ap);ap.ki=ap.maxKi()*sharedKi;ap.stamina=ap.maxStamina()*sharedSta;arms.setHealth(Math.max(.01,arms.getMaxHealth()*sharedHP));
  legs.setCollidable(false);arms.setCollidable(false);for(Player viewer:Bukkit.getOnlinePlayers())if(viewer!=legs)viewer.hidePlayer(plugin,legs);legs.hidePlayer(plugin,arms);
  arms.sendTitle("FUSION!","ARMS — aim, punch, use items",10,60,10);legs.sendTitle("FUSION!","LEGS — move, sprint, jump",10,60,10);
  arms.getWorld().spawnParticle(Particle.END_ROD,arms.getLocation().add(0,1,0),60,.7,1,.7,.08);arms.getWorld().playSound(arms.getLocation(),"dragonuniverse:transform",1,1);
 }
 public void end(Player p,String reason){Session s=sessions.get(p.getUniqueId());if(s==null)return;end(s,reason);}
 private void end(Session s,String reason){
  sessions.remove(s.arms);sessions.remove(s.legs);cooldowns.put(s.arms,tick+FusionMath.COOLDOWN_TICKS);cooldowns.put(s.legs,tick+FusionMath.COOLDOWN_TICKS);
  Player arms=Bukkit.getPlayer(s.arms),legs=Bukkit.getPlayer(s.legs);double hp=0,ki=0,sta=0;
  if(arms!=null){var ap=plugin.profile(arms);hp=FusionMath.fraction(arms.getHealth(),arms.getMaxHealth());ki=FusionMath.fraction(ap.ki,ap.maxKi());sta=FusionMath.fraction(ap.stamina,ap.maxStamina());ap.fusionPartner=null;ap.fusionPartnerRace=null;ap.fusionMethod=null;plugin.prepareFusion(arms);plugin.applyAttributes(arms);ap.ki=ap.infiniteKi()?ap.maxKi():ap.maxKi()*ki;ap.stamina=ap.maxStamina()*sta;if(!arms.isDead())arms.setHealth(Math.max(.01,Math.min(arms.getHealth(),arms.getMaxHealth()*hp)));arms.setCollidable(s.armsCollision);plugin.saveProfile(arms);arms.sendMessage("Fusion ended: "+reason);}
  if(legs!=null){var lp=plugin.profile(legs);plugin.applyAttributes(legs);lp.ki=lp.infiniteKi()?lp.maxKi():Math.min(lp.ki,lp.maxKi()*ki);lp.stamina=Math.min(lp.stamina,lp.maxStamina()*sta);if(!legs.isDead())legs.setHealth(Math.max(.01,Math.min(legs.getHealth(),legs.getMaxHealth()*hp)));legs.setCollidable(s.legsCollision);if(arms!=null)legs.showPlayer(plugin,arms);for(Player viewer:Bukkit.getOnlinePlayers())viewer.showPlayer(plugin,legs);plugin.saveProfile(legs);legs.sendMessage("Fusion ended: "+reason);}
 }
 public void shutdown(){for(Session s:new HashSet<>(sessions.values()))end(s,"server shutdown");Bukkit.removeRecipe(key);}
 public void tick(){
  tick++;if(tick%20==0){invites.values().removeIf(i->i.expires<tick);cooldowns.values().removeIf(t->t<=tick);}
  for(Dance d:new ArrayList<>(new HashSet<>(dances.values()))){Player a=Bukkit.getPlayer(d.a),b=Bukkit.getPlayer(d.b);if(tick>d.expires||!eligible(a,b)){dances.remove(d.a);dances.remove(d.b);if(a!=null)a.sendMessage("Dance cancelled.");if(b!=null)b.sendMessage("Dance cancelled.");continue;}
   boolean facing=a.getLocation().getDirection().dot(b.getLocation().toVector().subtract(a.getLocation().toVector()).normalize())>.3&&b.getLocation().getDirection().dot(a.getLocation().toVector().subtract(b.getLocation().toVector()).normalize())>.3;
   int held=a.isSneaking()&&b.isSneaking()&&facing?d.held+1:0;if(held>=40){dances.remove(d.a);dances.remove(d.b);start(a,b,FusionMath.Method.DANCE);}else{var next=new Dance(d.a,d.b,d.expires,held);dances.put(d.a,next);dances.put(d.b,next);}}
  for(Session s:new HashSet<>(sessions.values())){Player arms=Bukkit.getPlayer(s.arms),legs=Bukkit.getPlayer(s.legs);if(arms==null||legs==null||arms.isDead()||legs.isDead()||tick>=s.expires||!near(arms,legs,5)||arms.getGameMode()!=GameMode.SURVIVAL||legs.getGameMode()!=GameMode.SURVIVAL||arms.isInsideVehicle()||legs.isInsideVehicle()||arms.isGliding()||legs.isGliding()||arms.isFlying()||legs.isFlying()){end(s,"time expired or body unavailable");continue;}
   Location dest=legs.getLocation();dest.setYaw(arms.getLocation().getYaw());dest.setPitch(arms.getLocation().getPitch());if(arms.getLocation().distanceSquared(dest)>.0004&&!teleport(arms,dest)){end(s,"movement blocked");continue;}
   if(tick%5==0){arms.getWorld().spawnParticle(Particle.END_ROD,arms.getLocation().add(0,1,0),3,.35,.55,.35,.01);}}
 }
 public void reward(Player arms){Session s=sessions.get(arms.getUniqueId());if(s==null||legs(arms))return;Player l=Bukkit.getPlayer(s.legs);if(l!=null)plugin.profile(l).reward(12);plugin.profile(arms).reward(13);}
 @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){if(!(sender instanceof Player p))return true;if(plugin.lives().eliminated(p)){p.sendMessage("Your character has no lives remaining.");return true;}UUID id=p.getUniqueId();String op=args.length==0?"status":args[0].toLowerCase(Locale.ROOT);
  if(op.equals("status")){p.sendMessage(active(p)?label(p):"/fusion invite <player> <dance|potara> | /fusion accept <player> | /fusion leave. Potara: craft with 3 gold ingots, emerald, gold nugget.");return true;}
  if(op.equals("leave")){end(p,"player ended fusion");clearPending(id);return true;}
  if(op.equals("invite")&&args.length==3){Player target=Bukkit.getPlayerExact(args[1]);FusionMath.Method method;try{method=FusionMath.Method.valueOf(args[2].toUpperCase(Locale.ROOT));}catch(IllegalArgumentException ex){p.sendMessage("Use dance or potara.");return true;}if(!eligible(p,target)||dances.containsKey(id)||dances.containsKey(target.getUniqueId())){p.sendMessage("Both players must be available in base form within 3 blocks.");return true;}invites.put(target.getUniqueId(),new Invite(id,method,tick+600));target.sendMessage(p.getName()+" invites you to "+method+" fusion: /fusion accept "+p.getName());p.sendMessage("Invitation sent.");return true;}
  if(op.equals("accept")&&args.length==2){var i=invites.get(id);Player a=Bukkit.getPlayerExact(args[1]);if(i==null||a==null||!i.from.equals(a.getUniqueId())||i.expires<tick||!eligible(a,p)||dances.containsKey(id)||dances.containsKey(i.from)){p.sendMessage("No valid nearby invitation.");return true;}invites.remove(id);if(i.method==FusionMath.Method.POTARA)start(a,p,i.method);else{var d=new Dance(i.from,id,tick+300,0);dances.put(d.a,d);dances.put(d.b,d);a.sendMessage("Face each other and sneak together for two seconds.");p.sendMessage("Face each other and sneak together for two seconds.");}return true;}
  p.sendMessage("/fusion invite <player> <dance|potara> | /fusion accept <player> | /fusion status | /fusion leave");return true;
 }
 @Override public List<String> onTabComplete(CommandSender s,Command c,String l,String[] a){return a.length==1?List.of("invite","accept","status","leave"):a.length==2?Bukkit.getOnlinePlayers().stream().map(Player::getName).toList():a.length==3?List.of("dance","potara"):List.of();}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void move(PlayerMoveEvent e){if(e instanceof PlayerTeleportEvent||!active(e.getPlayer())||legs(e.getPlayer())||e.getTo()==null)return;if(e.getFrom().getWorld()!=e.getTo().getWorld()||e.getFrom().distanceSquared(e.getTo())<.00000001)return;Location from=e.getFrom().clone();from.setYaw(e.getTo().getYaw());from.setPitch(e.getTo().getPitch());e.setTo(from);}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void externalTeleport(PlayerTeleportEvent e){if(!internalTeleport.contains(e.getPlayer().getUniqueId()))end(e.getPlayer(),"external teleport");}
 @EventHandler(priority=EventPriority.LOWEST) public void quit(PlayerQuitEvent e){clearPending(e.getPlayer().getUniqueId());end(e.getPlayer(),"disconnect");}
 @EventHandler(priority=EventPriority.LOWEST) public void death(PlayerDeathEvent e){clearPending(e.getEntity().getUniqueId());end(e.getEntity(),"death");}
 @EventHandler public void join(PlayerJoinEvent e){for(Session s:new HashSet<>(sessions.values())){Player legs=Bukkit.getPlayer(s.legs);if(legs!=null)e.getPlayer().hidePlayer(plugin,legs);}}
 @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true) public void damage(EntityDamageEvent e){if(e.getEntity() instanceof Player p&&legs(p)){e.setCancelled(true);if(e.getCause()==EntityDamageEvent.DamageCause.FALL){Player arms=body(p);if(arms!=null&&!arms.isDead())arms.damage(e.getDamage());}}}
 @EventHandler(ignoreCancelled=true) public void target(EntityTargetLivingEntityEvent e){if(e.getTarget() instanceof Player p&&legs(p)){Player b=body(p);if(b==null)e.setCancelled(true);else e.setTarget(b);}}
 @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true) public void attack(EntityDamageByEntityEvent e){if(e.getDamager() instanceof Player p&&(legs(p)||e.getEntity() instanceof Player other&&partners(p,other)))e.setCancelled(true);if(e.getDamager() instanceof Projectile shot&&shot.getShooter() instanceof Player p&&legs(p))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST) public void interact(PlayerInteractEvent e){if(legs(e.getPlayer()))e.setCancelled(true);}
 @EventHandler public void entityInteract(PlayerInteractEntityEvent e){if(active(e.getPlayer())&&legs(e.getPlayer()))e.setCancelled(true);}
 @EventHandler public void consume(PlayerItemConsumeEvent e){if(legs(e.getPlayer()))e.setCancelled(true);}
 @EventHandler public void shoot(EntityShootBowEvent e){if(e.getEntity() instanceof Player p&&legs(p))e.setCancelled(true);}
 @EventHandler public void held(PlayerItemHeldEvent e){if(legs(e.getPlayer()))e.setCancelled(true);}
 @EventHandler public void swap(PlayerSwapHandItemsEvent e){if(legs(e.getPlayer()))e.setCancelled(true);}
 @EventHandler public void drop(PlayerDropItemEvent e){if(legs(e.getPlayer()))e.setCancelled(true);}
 @EventHandler public void pickup(EntityPickupItemEvent e){if(e.getEntity() instanceof Player p&&legs(p))e.setCancelled(true);}
 @EventHandler public void inventory(InventoryClickEvent e){if(e.getWhoClicked() instanceof Player p&&legs(p))e.setCancelled(true);}
 @EventHandler public void drag(InventoryDragEvent e){if(e.getWhoClicked() instanceof Player p&&legs(p))e.setCancelled(true);}
 @EventHandler public void open(InventoryOpenEvent e){if(e.getPlayer() instanceof Player p&&legs(p))e.setCancelled(true);}
 @EventHandler public void place(BlockPlaceEvent e){if(legs(e.getPlayer()))e.setCancelled(true);}
 @EventHandler public void breakBlock(BlockBreakEvent e){if(legs(e.getPlayer()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void commands(PlayerCommandPreprocessEvent e){if(!active(e.getPlayer()))return;String cmd=e.getMessage().substring(1).split(" ",2)[0].toLowerCase(Locale.ROOT);if(cmd.startsWith("dragonuniverse:"))cmd=cmd.substring("dragonuniverse:".length());if(cmd.equals("fusion")||(!legs(e.getPlayer())&&Set.of("ability","techniques","clash","cancelcharge","ki","mastery","progression").contains(cmd)))return;e.setCancelled(true);e.getPlayer().sendMessage("Command unavailable during fusion. /fusion leave");}
}
