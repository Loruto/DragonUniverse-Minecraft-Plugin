package com.kodari.dragonuniverse.world;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.form.Forms;
import com.kodari.dragonuniverse.combat.TechniqueProgression;
import com.kodari.dragonuniverse.rpg.MasterLessons;
import com.kodari.dragonuniverse.ui.TechniqueMenu;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.boss.*;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Optional world content uses administrator-placed destinations, not generated planets. */
public final class Adventures implements Listener {
 private final DragonUniversePlugin plugin;
 private final NamespacedKey scouter,master,masterSchool,boss;
 private final Map<UUID,Long> dodge=new HashMap<>(),zenkaiPending=new HashMap<>();
 private final Map<UUID,UUID> duelInvites=new HashMap<>();
 private final Map<UUID,Long> inviteUntil=new HashMap<>();
 private final Map<UUID,Duel> duels=new HashMap<>();
 private record Duel(UUID a,UUID b,Location fromA,Location fromB,long expires){}
 private long seconds;
 private final Set<UUID> entrants=new LinkedHashSet<>();
 private boolean registration; private Bracket<UUID> bracket; private Duel bracketDuel; private long nextMatchAt;
 private final Map<UUID,Long> travelUntil=new HashMap<>();
 private final Map<UUID,BossBar> bossBars=new HashMap<>();
 private final Map<UUID,Integer> bossPhase=new HashMap<>();
 private final Map<UUID,Long> bossNext=new HashMap<>();
 private final Set<UUID> activeBosses=new HashSet<>();
 private static final class LessonMenu implements InventoryHolder {Inventory inventory;final UUID owner,teacher;final MasterLessons.School school;final Map<Integer,String> actions=new HashMap<>();LessonMenu(UUID owner,UUID teacher,MasterLessons.School school){this.owner=owner;this.teacher=teacher;this.school=school;}public Inventory getInventory(){return inventory;}}
 public Adventures(DragonUniversePlugin p){plugin=p;scouter=new NamespacedKey(p,"scouter");master=new NamespacedKey(p,"master");masterSchool=new NamespacedKey(p,"master_school");boss=new NamespacedKey(p,"boss");}
 public ItemStack scouter(){var i=new ItemStack(Material.PAPER);var m=i.getItemMeta();m.displayName(Component.text("Ki Scouter"));m.setItemModel(new org.bukkit.NamespacedKey("dragonuniverse","scouter"));m.getPersistentDataContainer().set(scouter,PersistentDataType.BYTE,(byte)1);i.setItemMeta(m);return i;}
 @EventHandler public void loadBosses(EntitiesLoadEvent e){for(Entity en:e.getEntities())if(en instanceof Zombie&&en.getPersistentDataContainer().has(boss,PersistentDataType.BYTE))activeBosses.add(en.getUniqueId());}
 public void recipe(){for(World w:Bukkit.getWorlds())for(Zombie z:w.getEntitiesByClass(Zombie.class))if(z.getPersistentDataContainer().has(boss,PersistentDataType.BYTE))activeBosses.add(z.getUniqueId());var r=new ShapedRecipe(scouter,scouter());r.shape("IGI"," R ");r.setIngredient('I',Material.IRON_INGOT);r.setIngredient('G',Material.GREEN_STAINED_GLASS_PANE);r.setIngredient('R',Material.REDSTONE);Bukkit.removeRecipe(scouter);Bukkit.addRecipe(r);}
 private boolean tagged(ItemStack i,NamespacedKey k){return i!=null&&i.hasItemMeta()&&i.getItemMeta().getPersistentDataContainer().has(k,PersistentDataType.BYTE);}
 public boolean wearsScouter(Player p){return tagged(p.getInventory().getItemInOffHand(),scouter);}
 private boolean hasScouter(Player p){for(var i:p.getInventory().getContents())if(tagged(i,scouter))return true;return false;}
 private void scan(Player p){if(!hasScouter(p)){p.sendMessage("Craft a scouter: iron, green stained glass pane, iron / center redstone.");return;}var targets=p.getWorld().getNearbyEntities(p.getLocation(),32,24,32).stream().filter(e->e instanceof Player q&&q!=p&&!plugin.fusions().legs(q)&&p.canSee(q)&&q.getGameMode()!=GameMode.SPECTATOR&&plugin.profile(q).race!=null).map(e->(Player)e).sorted(Comparator.comparingDouble(q->q.getLocation().distanceSquared(p.getLocation()))).limit(5).toList();if(targets.isEmpty())p.sendMessage("No nearby readable Ki signatures.");for(Player q:targets){var d=plugin.profile(q);if(d.infiniteKi()){p.sendMessage(q.getName()+" | Artificial energy — Ki unreadable");continue;}p.sendMessage(q.getName()+" | PL "+(long)com.kodari.dragonuniverse.form.InstinctRules.power(d)+" | "+d.form+" | "+(int)q.getLocation().distance(p.getLocation())+"m");}}
 @EventHandler public void use(PlayerInteractEvent e){if(e.getHand()==EquipmentSlot.HAND&&e.getAction().isRightClick()&&tagged(e.getItem(),scouter)){e.setCancelled(true);if(!plugin.fusions().legs(e.getPlayer()))scan(e.getPlayer());}}
 private MasterLessons.School school(Entity teacher){
  if(!(teacher instanceof Villager)||!teacher.isValid()||!teacher.getPersistentDataContainer().has(master,PersistentDataType.BYTE))return null;
  String id=teacher.getPersistentDataContainer().get(masterSchool,PersistentDataType.STRING);
  return id==null?MasterLessons.School.GENERAL:MasterLessons.School.parse(id);
 }
 private boolean accessible(Player p,Entity teacher){
  return teacher!=null&&school(teacher)!=null&&p.getWorld()==teacher.getWorld()&&p.getLocation().distanceSquared(teacher.getLocation())<=36&&p.canSee(teacher);
 }
 private List<Entity> teachers(Player p){return p.getNearbyEntities(6,6,6).stream().filter(e->accessible(p,e)).toList();}
 public boolean nearMaster(Player p){return !teachers(p).isEmpty();}
 @EventHandler public void talk(PlayerInteractEntityEvent e){
  Entity teacher=e.getRightClicked();if(school(teacher)==null)return;e.setCancelled(true);
  if(e.getHand()==EquipmentSlot.HAND&&usable(e.getPlayer()))openLessons(e.getPlayer(),teacher);
 }
 private String lessonName(String id){int i=TechniqueMenu.IDS.indexOf(id);return i<0?id:TechniqueMenu.NAMES.get(i);}
 private void openLessons(Player p,Entity teacher){
  if(!usable(p)||!accessible(p,teacher))return;
  var school=school(teacher);var h=new LessonMenu(p.getUniqueId(),teacher.getUniqueId(),school);
  h.inventory=Bukkit.createInventory(h,27,Component.text(school.label()));var d=plugin.profile(p);
  int slot=0;
  for(String id:school.syllabus()){
   var r=TechniqueProgression.ALL.get(id);var result=MasterLessons.check(d,school,id);
   var item=new ItemStack(plugin.hasPack(p)?Material.PAPER:Material.FIRE_CHARGE);var meta=item.getItemMeta();
   if(plugin.hasPack(p))meta.setItemModel(new NamespacedKey("dragonuniverse",id));
   meta.displayName(Component.text(lessonName(id)));
   meta.lore(List.of(Component.text("Level "+r.level()+" | "+MasterLessons.cost(school,id)+" TP"),Component.text(switch(result){
    case LEARNED->"Click to learn";case ALREADY_KNOWN->"Already learned";case LEVEL_REQUIRED->"Level too low";case INSUFFICIENT_POINTS->"Insufficient training points";case INCOMPLETE_CHARACTER->"Complete character creation";default->"Not taught here";
   })));item.setItemMeta(meta);h.inventory.setItem(slot,item);h.actions.put(slot++,id);
  }
  var info=new ItemStack(Material.BOOK);var im=info.getItemMeta();im.displayName(Component.text(school.label()));im.lore(List.of(Component.text("Your training points: "+d.trainingPoints),Component.text(school==MasterLessons.School.GENERAL?"General curriculum":"Specialist lessons: up to 25% lower cost")));info.setItemMeta(im);h.inventory.setItem(20,info);
  var item=new ItemStack(Material.EXPERIENCE_BOTTLE);var meta=item.getItemMeta();meta.displayName(Component.text("Claim training challenge: "+d.trainingKills+"/5"));item.setItemMeta(meta);h.inventory.setItem(22,item);h.actions.put(22,"claim");p.openInventory(h.inventory);
 }
 private void teach(Player p,MasterLessons.School school,String id){
  var d=plugin.profile(p);var result=MasterLessons.learn(d,school,id);
  if(result==MasterLessons.Result.LEARNED){plugin.saveProfile(p);p.sendMessage("§7"+school.label()+" has taught you "+lessonName(id)+".");return;}
  p.sendMessage(switch(result){case ALREADY_KNOWN->"You already know this technique.";case LEVEL_REQUIRED->"You must reach level "+TechniqueProgression.ALL.get(id).level()+".";case INSUFFICIENT_POINTS->"This lesson costs "+MasterLessons.cost(school,id)+" training points.";case INCOMPLETE_CHARACTER->"Complete your character first.";default->"This master does not teach that technique.";});
 }
 @EventHandler public void lessonClick(InventoryClickEvent e){
  if(!(e.getView().getTopInventory().getHolder() instanceof LessonMenu h))return;e.setCancelled(true);
  if(!(e.getWhoClicked() instanceof Player p)||!h.owner.equals(p.getUniqueId())||!e.isLeftClick()||e.isShiftClick())return;
  String action=h.actions.get(e.getRawSlot());if(action==null)return;
  Bukkit.getScheduler().runTask(plugin,()->{
   if(!p.isOnline()||!usable(p)||p.getOpenInventory().getTopInventory().getHolder()!=h)return;
   Entity teacher=Bukkit.getEntity(h.teacher);
   if(!accessible(p,teacher)||school(teacher)!=h.school){p.closeInventory();return;}
   if(action.equals("claim"))training(p,new String[]{"claim"});else teach(p,h.school,action);
   if(p.isOnline()&&p.getOpenInventory().getTopInventory().getHolder()==h)openLessons(p,teacher);
  });
 }
 @EventHandler public void lessonDrag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof LessonMenu)e.setCancelled(true);}
 private void tickBosses(){for(UUID id:new HashSet<>(activeBosses)){Entity en=Bukkit.getEntity(id);if(!(en instanceof Zombie z)||!z.isValid()||z.isDead()){activeBosses.remove(id);bossNext.remove(id);bossPhase.remove(id);BossBar bar=bossBars.remove(id);if(bar!=null)bar.removeAll();continue;}double hp=z.getHealth()/z.getMaxHealth();int phase=hp<=.30?3:hp<=.65?2:1;BossBar bar=bossBars.computeIfAbsent(id,k->Bukkit.createBossBar("Elite Galactic Warrior",BarColor.PURPLE,BarStyle.SEGMENTED_10));bar.setProgress(Math.max(0,Math.min(1,hp)));bar.setTitle("Elite Galactic Warrior | Phase "+phase);var viewers=z.getNearbyEntities(32,24,32).stream().filter(e->e instanceof Player p&&p.getGameMode()==GameMode.SURVIVAL&&plugin.profile(p).race!=null&&!inDuel(p)&&!plugin.fusions().legs(p)).map(e->(Player)e).toList();for(Player p:new ArrayList<>(bar.getPlayers()))if(!viewers.contains(p))bar.removePlayer(p);for(Player p:viewers)bar.addPlayer(p);if(bossPhase.getOrDefault(id,0)!=phase){bossPhase.put(id,phase);var attack=z.getAttribute(Attribute.ATTACK_DAMAGE);if(attack!=null)attack.setBaseValue(10+phase*3);z.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,z.getLocation().add(0,1,0),30,1,1,1,.08);}
 if(viewers.isEmpty()||seconds<bossNext.getOrDefault(id,0L))continue;bossNext.put(id,seconds+(phase==3?5:8));Location origin=z.getLocation().clone();z.getWorld().spawnParticle(Particle.END_ROD,origin.clone().add(0,1,0),35,2,.4,2,.04);z.getWorld().playSound(origin,Sound.ENTITY_ENDER_DRAGON_GROWL,.5f,1.5f);Bukkit.getScheduler().runTaskLater(plugin,()->{if(!z.isValid()||z.isDead()||z.getWorld()!=origin.getWorld()||z.getLocation().distanceSquared(origin)>25)return;for(Entity target:origin.getWorld().getNearbyEntities(origin,4,3,4)){if(target instanceof Player p&&p.getGameMode()==GameMode.SURVIVAL&&!inDuel(p)&&!plugin.fusions().legs(p)&&plugin.profile(p).race!=null&&p.getLocation().distanceSquared(origin)<=16){p.damage(4+phase*3,z);}}origin.getWorld().spawnParticle(Particle.CLOUD,origin.clone().add(0,.5,0),45,2,.3,2,.1);},20);}}
 @EventHandler(ignoreCancelled=true,priority=EventPriority.HIGHEST) public void instinct(EntityDamageEvent e){
  if(!(e.getEntity() instanceof Player p)||plugin.fusions().active(p)||p.getGameMode()!=GameMode.SURVIVAL||e.getDamage()<=0)return;
  var d=plugin.profile(p);if(!Forms.instinct(d.form))return;
  UUID id=p.getUniqueId();long now=System.currentTimeMillis();
  if(d.form.equals("ultra_instinct")){
   double threat=InstinctThreats.power(plugin,boss,InstinctThreats.source(e),p);
   if(Double.isNaN(threat)||!com.kodari.dragonuniverse.form.InstinctRules.evade(d,threat,ThreadLocalRandom.current().nextDouble()))return;
   e.setCancelled(true);
   // Throttle feedback, not evasion: multiple simultaneous hits remain independently avoidable.
   if(dodge.getOrDefault(id,0L)<=now){dodge.put(id,now+300);dodgeEffect(p);}
   return;
  }
  // Sign retains its imperfect, stamina- and Ki-limited dodge.
  if(!(e instanceof EntityDamageByEntityEvent)||dodge.getOrDefault(id,0L)>now||!d.hasKi(10)||d.stamina<12)return;
  if(ThreadLocalRandom.current().nextDouble()<Forms.dodgeChance(d)){
   d.spendKi(10);d.stamina-=12;dodge.put(id,now+1750);e.setCancelled(true);dodgeEffect(p);
  }
 }
 private void dodgeEffect(Player p){
  p.getWorld().spawnParticle(Particle.CLOUD,p.getLocation().add(0,1,0),12,.3,.5,.3,.04);
  p.playSound(p.getLocation(),"minecraft:entity.enderman.teleport",.35f,1.8f);
 }

 @EventHandler(ignoreCancelled=true,priority=EventPriority.MONITOR) public void nearDeath(EntityDamageByEntityEvent e){if(!(e.getEntity() instanceof Player p)||!(e.getDamager() instanceof Monster)||plugin.fusions().active(p)||p.getGameMode()!=GameMode.SURVIVAL)return;var d=plugin.profile(p);double after=p.getHealth()-e.getFinalDamage(),limit=p.getMaxHealth()*.15;if(d.race==Profile.Race.SAIYAN&&d.zenkai<10&&p.getHealth()>limit&&after>0&&after<=limit&&System.currentTimeMillis()-d.lastZenkai>=1800000){zenkaiPending.putIfAbsent(p.getUniqueId(),seconds+30);p.sendMessage("Zenkai opportunity: survive and recover to half health.");}}
 @EventHandler public void kill(EntityDeathEvent e){if(plugin.isCampaignBoss(e.getEntity()))return;Player p=e.getEntity().getKiller();if(p==null||p.getGameMode()!=GameMode.SURVIVAL||plugin.fusions().active(p)||!(e.getEntity() instanceof Monster)||plugin.profile(p).race==null)return;var d=plugin.profile(p);if(d.trainingKills<5){d.trainingKills++;if(d.trainingKills==5)p.sendMessage("Training challenge complete: /training claim");}if(e.getEntity().getPersistentDataContainer().has(boss,PersistentDataType.BYTE)){d.reward(350);d.trainingPoints=Math.min(10000,d.trainingPoints+15);p.sendMessage("World boss defeated! +350 XP, +15 training points.");plugin.saveProfile(p);}else if(plugin.getConfig().getBoolean("adventure.random-bosses",true)&&ThreadLocalRandom.current().nextDouble()<.002&&p.getWorld().getNearbyEntities(p.getLocation(),48,48,48).stream().noneMatch(q->q.getPersistentDataContainer().has(boss,PersistentDataType.BYTE))){var loc=e.getEntity().getLocation();Bukkit.getScheduler().runTask(plugin,()->spawnBoss(loc));}}
 private void spawnBoss(Location loc){if(activeBosses.size()>=16||loc.getWorld()==null||!loc.getWorld().isChunkLoaded(loc.getBlockX()>>4,loc.getBlockZ()>>4))return;Zombie z=loc.getWorld().spawn(loc,Zombie.class);z.customName(Component.text("Elite Galactic Warrior"));z.setCustomNameVisible(true);z.getPersistentDataContainer().set(boss,PersistentDataType.BYTE,(byte)1);z.setRemoveWhenFarAway(true);z.setBaby(false);activeBosses.add(z.getUniqueId());var hp=z.getAttribute(Attribute.MAX_HEALTH);if(hp!=null){hp.setBaseValue(160);z.setHealth(z.getMaxHealth());}var attack=z.getAttribute(Attribute.ATTACK_DAMAGE);if(attack!=null)attack.setBaseValue(12);loc.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,loc.add(0,1,0),40,1,1,1,.1);}
 private Location location(String key){try{return plugin.getConfig().getLocation("adventure."+key);}catch(IllegalArgumentException ex){return null;}}
 private boolean nearby(Player p,Location l,double radius){return l!=null&&l.getWorld()==p.getWorld()&&p.getLocation().distanceSquared(l)<=radius*radius;}
 private boolean usable(Player p){return p.getGameMode()==GameMode.SURVIVAL&&!p.isDead()&&!plugin.lives().eliminated(p)&&!plugin.fusions().active(p)&&!duels.containsKey(p.getUniqueId())&&plugin.profile(p).race!=null;}
 private void training(Player p,String[] a){var d=plugin.profile(p);String op=a.length==0?"status":a[0].toLowerCase(Locale.ROOT);if(!usable(p)){p.sendMessage("Training requires an unfused survival character outside a duel.");return;}switch(op){
  case "claim"->{if(d.trainingKills<5){p.sendMessage("Defeat five hostile mobs first.");return;}d.trainingKills=0;d.trainingPoints=Math.min(10000,d.trainingPoints+5);d.reward(75);plugin.saveProfile(p);p.sendMessage("+5 training points, +75 XP.");}
  case "learn"->{
   if(a.length!=2||!TechniqueProgression.ALL.containsKey(a[1].toLowerCase(Locale.ROOT))){p.sendMessage("/training learn <technique>");return;}
   String id=a[1].toLowerCase(Locale.ROOT);
   var best=teachers(p).stream().map(this::school).filter(s->s.teaches(id)).min(Comparator.comparingInt(s->MasterLessons.cost(s,id)));
   if(best.isEmpty()){p.sendMessage("Find a nearby master who teaches "+lessonName(id)+".");return;}
   teach(p,best.get(),id);
  }
  case "masters"->{p.sendMessage("Seek the Turtle, Saiyan, Namekian, Precision Ki and Divine Arts masters. Right-click a teacher to view their curriculum.");for(var school:MasterLessons.School.values())p.sendMessage(school.label()+": "+school.syllabus().stream().map(this::lessonName).collect(java.util.stream.Collectors.joining(", ")));}
  case "gravity"->plugin.startGravityTraining(p,a);
  default->p.sendMessage("Training points: "+d.trainingPoints+" | Mob challenge: "+d.trainingKills+"/5 | Zenkai: "+d.zenkai+"/10 | /training claim | /training learn <technique> | /training gravity");
 }}
 public void command(Player p,String cmd,String[] a){switch(cmd){case "training"->training(p,a);case "scouter"->scan(p);case "boss"->p.sendMessage("Defeat elite Galactic Warriors for XP and training points. Boss spawning is configured by staff.");case "planet"->{if(!usable(p))return;if(a.length==0){var section=plugin.getConfig().getConfigurationSection("adventure.planets");p.sendMessage("Destinations: "+(section==null?Set.of():section.getKeys(false)));return;}String id=a[0].toLowerCase(Locale.ROOT);if(!id.matches("[a-z0-9_-]{1,24}"))return;Location l=location("planets."+id);var d=plugin.profile(p);if(l==null||d.level()<5||!d.hasKi(50)){p.sendMessage("Unknown destination, or requires level 5 and 50 Ki.");return;}if(!d.form.equals("base")||d.kaioken!=0||seconds<travelUntil.getOrDefault(p.getUniqueId(),0L)){p.sendMessage("Planet travel requires base form and a 60-second travel cooldown.");return;}if(l.getWorld()==null||!l.getWorld().getWorldBorder().isInside(l)||!l.getBlock().isPassable()||!l.clone().add(0,1,0).getBlock().isPassable()||!l.clone().subtract(0,1,0).getBlock().getType().isSolid()){p.sendMessage("Destination is unsafe. Ask staff to relocate it.");return;}if(p.teleport(l)){d.spendKi(50);travelUntil.put(p.getUniqueId(),seconds+60);plugin.saveProfile(p);p.sendMessage("Arrived at "+id); }}case "tournament"->duel(p,a);}}
 private Duel startMatch(Player p,Player other){Location aLoc=location("arena-a"),bLoc=location("arena-b");if(aLoc==null||bLoc==null||aLoc.getWorld()!=bLoc.getWorld()||!duels.isEmpty()||!usable(p)||!usable(other))return null;var d=new Duel(p.getUniqueId(),other.getUniqueId(),p.getLocation(),other.getLocation(),seconds+180);plugin.prepareFusion(p);plugin.prepareFusion(other);if(!p.teleport(aLoc))return null;if(!other.teleport(bLoc)){p.teleport(d.fromA);return null;}clearDuelInvites(d.a);clearDuelInvites(d.b);duels.put(d.a,d);duels.put(d.b,d);p.sendMessage("Sparring started: first to lethal damage loses (no death).");other.sendMessage("Sparring started.");return d;}
 private void duel(Player p,String[] a){String op=a.length==0?"status":a[0].toLowerCase(Locale.ROOT);UUID id=p.getUniqueId();
  if(op.equals("open")||op.equals("start")||op.equals("cancel")){if(!p.hasPermission("dragonuniverse.admin")){p.sendMessage("Staff only.");return;}if(op.equals("cancel")){registration=false;entrants.clear();bracket=null;if(bracketDuel!=null)finish(bracketDuel,"tournament cancelled");bracketDuel=null;Bukkit.broadcast(Component.text("Tournament cancelled."));return;}if(op.equals("open")){if(bracket!=null||registration){p.sendMessage("Tournament already open.");return;}entrants.clear();registration=true;Bukkit.broadcast(Component.text("Tournament registration: /tournament join"));return;}if(!registration||entrants.size()<2||!duels.isEmpty()||location("arena-a")==null||location("arena-b")==null||location("arena-a").getWorld()!=location("arena-b").getWorld()){p.sendMessage("Requires registration, at least two entrants and an available configured arena.");return;}registration=false;var list=new ArrayList<>(entrants);Collections.shuffle(list);bracket=new Bracket<>(list);nextMatchAt=seconds+3;Bukkit.broadcast(Component.text("Tournament started with "+list.size()+" fighters."));return;}
  if(op.equals("join")){if(!registration||!usable(p)||entrants.size()>=16){p.sendMessage("Registration unavailable or full.");return;}entrants.add(id);p.sendMessage("Tournament registration: "+entrants.size()+"/16");return;}
  if(op.equals("leave")){clearDuelInvites(id);Duel d=duels.get(id);if(d!=null)finish(d,"forfeit",id.equals(d.a)?d.b:d.a);entrants.remove(id);return;}
  if(op.equals("status")){p.sendMessage("Tournament: "+(registration?"registration "+entrants.size():bracket!=null?"in progress":"closed")+" | /tournament join | leave | invite <player> | accept <player>");return;}
  if(bracket!=null||!usable(p)||a.length!=2)return;Player other=Bukkit.getPlayerExact(a[1]);if(other==null||other==p||!usable(other))return;if(op.equals("invite")){duelInvites.put(other.getUniqueId(),id);inviteUntil.put(other.getUniqueId(),seconds+30);other.sendMessage(p.getName()+" invites you to a duel: /tournament accept "+p.getName());return;}if(!op.equals("accept")||!other.getUniqueId().equals(duelInvites.get(id))||inviteUntil.getOrDefault(id,0L)<seconds)return;if(startMatch(p,other)==null){p.sendMessage("Arena unavailable or already occupied.");return;}duelInvites.remove(id);inviteUntil.remove(id);
 }
 private void tickBracket(){if(bracket==null||bracketDuel!=null||!duels.isEmpty()||seconds<nextMatchAt)return;var match=bracket.nextMatch();if(match==null){UUID champion=bracket.champion();Player winner=champion==null?null:Bukkit.getPlayer(champion);if(winner!=null&&entrants.contains(champion)){var d=plugin.profile(winner);d.reward(500);d.trainingPoints=Math.min(10000,d.trainingPoints+20);plugin.saveProfile(winner);Bukkit.broadcast(Component.text("Tournament champion: "+winner.getName()+"! +500 XP, +20 TP"));}else Bukkit.broadcast(Component.text("Tournament ended without an eligible champion."));bracket=null;entrants.clear();return;}Player a=Bukkit.getPlayer(match.a()),b=Bukkit.getPlayer(match.b());boolean aa=a!=null&&entrants.contains(match.a())&&usable(a),bb=b!=null&&entrants.contains(match.b())&&usable(b);if(!aa||!bb){bracket.resolve(aa?match.a():bb?match.b():null);nextMatchAt=seconds+2;return;}bracketDuel=startMatch(a,b);if(bracketDuel==null){bracket=null;entrants.clear();Bukkit.broadcast(Component.text("Tournament stopped: arena unavailable."));return;}for(Player p:List.of(a,b)){plugin.base(p);var d=plugin.profile(p);p.setHealth(p.getMaxHealth());d.ki=d.maxKi();d.stamina=d.maxStamina();}Bukkit.broadcast(Component.text("Tournament match: "+a.getName()+" vs "+b.getName()));}
 @EventHandler(ignoreCancelled=true,priority=EventPriority.HIGHEST) public void duelDamage(EntityDamageEvent e){if(!(e.getEntity() instanceof Player p))return;var d=duels.get(p.getUniqueId());if(d==null)return;if(e instanceof EntityDamageByEntityEvent hit){Entity attacker=hit.getDamager();if(attacker instanceof Projectile pr&&pr.getShooter() instanceof Entity en)attacker=en;if(!canInteractCombat(attacker.getUniqueId(),p.getUniqueId())){e.setCancelled(true);return;}}if(e.getFinalDamage()>=p.getHealth()){e.setCancelled(true);Bukkit.getScheduler().runTask(plugin,()->finish(d,p.getName()+" lost",p.getUniqueId().equals(d.a)?d.b:d.a));}}
 @EventHandler(ignoreCancelled=true,priority=EventPriority.LOW) public void duelAttack(EntityDamageByEntityEvent e){Entity en=e.getDamager();if(en instanceof Projectile pr&&pr.getShooter() instanceof Entity shooter)en=shooter;UUID a=en.getUniqueId(),b=e.getEntity().getUniqueId();if((duels.containsKey(a)||duels.containsKey(b))&&!canInteractCombat(a,b))e.setCancelled(true);}
 private void finish(Duel d,String why){finish(d,why,null);}
 private void finish(Duel d,String why,UUID winner){if(duels.get(d.a)!=d)return;duels.remove(d.a);duels.remove(d.b);for(UUID id:List.of(d.a,d.b)){Player p=Bukkit.getPlayer(id);if(p!=null&&!p.isDead()){plugin.prepareFusion(p);p.teleport(id.equals(d.a)?d.fromA:d.fromB);p.sendMessage("Duel ended: "+why);}}if(bracketDuel==d){bracketDuel=null;if(bracket!=null){bracket.resolve(winner);nextMatchAt=seconds+5;}}}
 @EventHandler public void quit(PlayerQuitEvent e){UUID id=e.getPlayer().getUniqueId();clearDuelInvites(id);zenkaiPending.remove(id);dodge.remove(id);Duel d=duels.get(id);entrants.remove(id);if(d!=null)finish(d,"disconnect",id.equals(d.a)?d.b:d.a);}
 public void clearCharacter(Player p){UUID id=p.getUniqueId();clearDuelInvites(id);zenkaiPending.remove(id);dodge.remove(id);Duel d=duels.get(id);if(d!=null)finish(d,"character reset",id.equals(d.a)?d.b:d.a);}
 @EventHandler public void death(PlayerDeathEvent e){clearCharacter(e.getEntity());}
 public boolean inDuel(Player p){return duels.containsKey(p.getUniqueId());}
 private UUID opponent(UUID id){Duel d=duels.get(id);return d==null?null:id.equals(d.a)?d.b:d.a;}
 public boolean canInteractCombat(UUID a,UUID b){return CombatIsolation.permits(a,opponent(a),b,opponent(b));}
 private void clearDuelInvites(UUID id){duelInvites.entrySet().removeIf(e->{if(e.getKey().equals(id)||e.getValue().equals(id)){inviteUntil.remove(e.getKey());return true;}return false;});}

 public void tick(){seconds++;tickBosses();inviteUntil.entrySet().removeIf(e->{if(e.getValue()<seconds){duelInvites.remove(e.getKey());return true;}return false;});for(Duel d:new HashSet<>(duels.values())){Player a=Bukkit.getPlayer(d.a),b=Bukkit.getPlayer(d.b);Location center=location("arena-a");boolean aa=a!=null&&nearby(a,center,40),bb=b!=null&&nearby(b,center,40);if(!aa||!bb)finish(d,"left arena",aa?d.a:bb?d.b:null);else if(seconds>=d.expires){double ah=a.getHealth()/a.getMaxHealth(),bh=b.getHealth()/b.getMaxHealth();finish(d,"timeout",ah>bh?d.a:bh>ah?d.b:null);}}
  tickBracket();
  for(var entry:new ArrayList<>(zenkaiPending.entrySet())){Player p=Bukkit.getPlayer(entry.getKey());if(p==null||p.isDead()||plugin.fusions().active(p)||seconds>entry.getValue()+120){zenkaiPending.remove(entry.getKey());continue;}if(seconds>=entry.getValue()&&p.getHealth()>=p.getMaxHealth()*.5){var d=plugin.profile(p);if(d.race==Profile.Race.SAIYAN&&d.zenkai<10&&System.currentTimeMillis()-d.lastZenkai>=1800000){d.zenkai++;if(d.form.equals("base")&&d.kaioken==0){int old=d.mastery.getOrDefault("base",0);d.mastery.put("base",Math.min(100,old+10));if(old<20&&old+10>=20)p.sendMessage("Super Saiyan awakened through survival! /transform ssj");}d.lastZenkai=System.currentTimeMillis();plugin.saveProfile(p);p.sendMessage("Zenkai! Permanent +2% base melee and Ki damage ("+d.zenkai+"/10).");}zenkaiPending.remove(entry.getKey());}}

 }
 public void admin(Player p,String[] a){String op=a[0].toLowerCase(Locale.ROOT);switch(op){case "setplanet"->{if(a.length!=2||!a[1].matches("[a-zA-Z0-9_-]{1,24}"))throw new IllegalArgumentException("setplanet <id>");plugin.getConfig().set("adventure.planets."+a[1].toLowerCase(Locale.ROOT),p.getLocation());}case "setarena"->{if(a.length!=2||!Set.of("a","b").contains(a[1]))throw new IllegalArgumentException("setarena <a|b>");plugin.getConfig().set("adventure.arena-"+a[1],p.getLocation());}case "setgravity"->{if(a.length>2)throw new IllegalArgumentException("setgravity [radius 4-32]");int radius=a.length==2?Integer.parseInt(a[1]):plugin.getConfig().getInt("adventure.gravity-radius",8);if(radius<4||radius>32)throw new IllegalArgumentException("Radius must be 4-32 blocks");plugin.getConfig().set("adventure.gravity",p.getLocation());plugin.getConfig().set("adventure.gravity-radius",radius);}case "gravityradius"->{if(a.length!=2||!plugin.getConfig().isSet("adventure.gravity"))throw new IllegalArgumentException("Set a chamber first; gravityradius <4-32>");int radius=Integer.parseInt(a[1]);if(radius<4||radius>32)throw new IllegalArgumentException("Radius must be 4-32 blocks");plugin.getConfig().set("adventure.gravity-radius",radius);}case "gravitymax"->{if(a.length!=2)throw new IllegalArgumentException("gravitymax <2g|5g|10g>");int tier=com.kodari.dragonuniverse.rpg.GravityRules.parse(a[1]);if(tier==0)throw new IllegalArgumentException("gravitymax <2g|5g|10g>");plugin.getConfig().set("adventure.gravity-maximum-tier",tier);}case "spawnmaster"->{var school=a.length==1?MasterLessons.School.GENERAL:MasterLessons.School.parse(a[1]);if(a.length>2||school==null)throw new IllegalArgumentException("spawnmaster <"+String.join("|",MasterLessons.School.ids())+">");Villager v=p.getWorld().spawn(p.getLocation(),Villager.class);v.customName(Component.text(school.label()));v.setCustomNameVisible(true);v.setAI(false);v.setInvulnerable(true);v.setPersistent(true);v.getPersistentDataContainer().set(master,PersistentDataType.BYTE,(byte)1);v.getPersistentDataContainer().set(masterSchool,PersistentDataType.STRING,school.id());}case "spawnboss"->spawnBoss(p.getLocation());default->throw new IllegalArgumentException("Unknown world command");}plugin.saveConfig();p.sendMessage("World setting applied.");}
 public void shutdown(){bracket=null;registration=false;entrants.clear();bossBars.values().forEach(BossBar::removeAll);bossBars.clear();activeBosses.clear();for(Duel d:new HashSet<>(duels.values()))finish(d,"server shutdown");Bukkit.removeRecipe(scouter);}
}
