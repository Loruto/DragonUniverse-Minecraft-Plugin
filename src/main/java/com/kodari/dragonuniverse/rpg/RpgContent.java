package com.kodari.dragonuniverse.rpg;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import net.kyori.adventure.text.Component;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Main-thread RPG content. Campaign encounters are owned by one participant. */
public final class RpgContent implements Listener {
 private final DragonUniversePlugin plugin;
 private final NamespacedKey gear, ownerKey, gravityPressure;
 private static final Map<String,Material> ITEMS=Map.of("dragon_radar",Material.COMPASS,"senzu",Material.PAPER,"training_weights",Material.PAPER,"battle_armor",Material.LEATHER_CHESTPLATE,"power_pole",Material.STICK);
 private record Encounter(UUID entity,String stage,long expires){}
 private static final class Trial {final String type;final TrainingRules.Tier tier;final Location origin;Location last;int ticks,kills;double distance;boolean flightSample;Trial(String type,TrainingRules.Tier tier,Location loc){this.type=type;this.tier=tier;origin=loc.clone();last=loc.clone();}}
 private final Map<UUID,Encounter> encounters=new HashMap<>();
 private final Map<UUID,Trial> trials=new HashMap<>();
 private final Map<UUID,Long> radarNext=new HashMap<>(), aerialNext=new HashMap<>(), launchNext=new HashMap<>();
 private final Map<UUID,UUID> lastTarget=new HashMap<>();
 private final Map<UUID,Long> targetUntil=new HashMap<>();
 private final Map<UUID,Long> launcher=new HashMap<>();
 private long seconds;
 public RpgContent(DragonUniversePlugin plugin){this.plugin=plugin;gear=new NamespacedKey(plugin,"rpg_gear");ownerKey=new NamespacedKey(plugin,"campaign_owner");gravityPressure=new NamespacedKey(plugin,"gravity_pressure");}
 private boolean normal(Player p){return p.isOnline()&&!p.isDead()&&!plugin.lives().eliminated(p)&&p.getGameMode()==GameMode.SURVIVAL&&plugin.profile(p).race!=null&&!plugin.fusions().active(p)&&!plugin.adventures().inDuel(p);}
 public ItemStack item(String id){Material m=ITEMS.get(id);if(m==null)throw new IllegalArgumentException("unknown equipment");var i=new ItemStack(m);var meta=i.getItemMeta();meta.displayName(Component.text(id.replace('_',' ')));meta.setItemModel(new NamespacedKey(plugin,id));meta.getPersistentDataContainer().set(gear,PersistentDataType.STRING,id);if(meta instanceof LeatherArmorMeta armor)armor.setColor(Color.fromRGB(0x384B82));i.setItemMeta(meta);return i;}
 private boolean is(ItemStack i,String id){return i!=null&&i.hasItemMeta()&&id.equals(i.getItemMeta().getPersistentDataContainer().get(gear,PersistentDataType.STRING))&&i.getType()==ITEMS.get(id);}
 private void recipe(String id,String[] shape,Map<Character,Material> ingredients){var key=new NamespacedKey(plugin,id);Bukkit.removeRecipe(key);var r=new ShapedRecipe(key,item(id));r.shape(shape);ingredients.forEach(r::setIngredient);Bukkit.addRecipe(r);}
 public void recipes(){recipe("dragon_radar",new String[]{"IRI","RCR","IRI"},Map.of('I',Material.IRON_INGOT,'R',Material.REDSTONE,'C',Material.COMPASS));recipe("senzu",new String[]{" S "," E "," S "},Map.of('S',Material.WHEAT_SEEDS,'E',Material.EMERALD));recipe("training_weights",new String[]{"I I"," L ","I I"},Map.of('I',Material.IRON_INGOT,'L',Material.LEATHER));recipe("battle_armor",new String[]{"I I","ILI","III"},Map.of('I',Material.IRON_INGOT,'L',Material.LEATHER_CHESTPLATE));recipe("power_pole",new String[]{" R "," S "," R "},Map.of('R',Material.REDSTONE,'S',Material.STICK));}
 public boolean command(Player p,String cmd,String[] args){var d=plugin.profile(p);String a=args.length==0?"":args[0].toLowerCase(Locale.ROOT);UUID id=p.getUniqueId();
  if(cmd.equals("character")){if(a.equals("create")&&args.length>=3&&p.getGameMode()==GameMode.SURVIVAL&&!plugin.fusions().active(p)&&!plugin.adventures().inDuel(p)&&d.trait.isEmpty()){try{var race=Profile.Race.valueOf(args[1].toUpperCase(Locale.ROOT));String name=String.join(" ",Arrays.copyOfRange(args,2,args.length));if(!RpgRules.validName(name)||d.race!=null&&d.race!=race)throw new IllegalArgumentException();d.race=race;if(RpgRules.create(d,name,ThreadLocalRandom.current())){plugin.refresh(p);p.sendMessage("Character created: "+d.fullName()+" ["+d.surnameRarity+"] | "+d.race+" | boon: "+d.trait+" | flaw: "+d.flaw);}}catch(IllegalArgumentException ex){p.sendMessage("Choose your existing race or a new race and a 3-20 character name.");}}else p.sendMessage("Character: "+d.characterName+" | Race: "+d.race+" | Boon: "+d.trait+" | Flaw: "+d.flaw+" | /character create <race> <name> (one time)");return true;}
  if(cmd.equals("power")){if(!normal(p))return true;if(args.length==0){p.sendMessage("Released power: "+d.release+"% | /power <10-100>");return true;}try{int n=Integer.parseInt(a);if(n<10||n>100)throw new IllegalArgumentException();d.release=n;plugin.saveProfile(p);p.getWorld().spawnParticle(Particle.END_ROD,p.getLocation().add(0,1,0),12,.5,.5,.5,.03);p.sendMessage("Power release: "+n+"%");}catch(IllegalArgumentException ex){p.sendMessage("/power <10-100>");}return true;}
  if(cmd.equals("campaign")){if(!normal(p))return true;var s=RpgRules.stage(d);if(s==null){p.sendMessage("Campaign completed!");return true;}if(a.equals("fight")){if(!RpgRules.ready(d)){p.sendMessage("Complete the objectives first.");return true;}spawn(p,s);}else if(a.equals("abandon")){end(id);p.sendMessage("Encounter abandoned; campaign progress retained.");}else p.sendMessage(s.saga()+" | "+s.boss()+" | Level "+d.level()+"/"+s.level()+" | Hostile enemies "+d.campaignKills+"/"+s.kills()+" | /campaign fight");return true;}
  if(cmd.equals("specialtrain")){specialTraining(p,args);return true;}
  if(cmd.equals("aerial")){if(!normal(p))return true;if(a.equals("slam")){if(plugin.armGroundSlam(p))launcher.remove(id);return true;}if(a.equals("launch")){plugin.cancelGroundSlamArm(id);launcher.put(id,System.currentTimeMillis()+5000);p.sendMessage("Next valid melee hit launches your target (15 stamina).");return true;}if(a.equals("pursue")){Entity target=Bukkit.getEntity(lastTarget.getOrDefault(id,new UUID(0,0)));if(!(target instanceof LivingEntity l)||!l.isValid()||l.getWorld()!=p.getWorld()||p.getLocation().distanceSquared(l.getLocation())>144||targetUntil.getOrDefault(id,0L)<System.currentTimeMillis()||d.stamina<12||seconds<aerialNext.getOrDefault(id,0L)||!p.hasLineOfSight(l)||l instanceof Player q&&(!p.canSee(q)||plugin.fusions().legs(q)||!plugin.adventures().canInteractCombat(id,q.getUniqueId()))){p.sendMessage("No reachable recent combat target or not enough stamina.");return true;}Vector dir=l.getLocation().toVector().subtract(p.getLocation().toVector());if(dir.lengthSquared()<1)return true;d.stamina-=12;aerialNext.put(id,seconds+3);p.setVelocity(dir.normalize().multiply(1.35));return true;}if(a.equals("burst")&&plugin.isKiFlying(p)&&d.hasKi(15)&&seconds>=aerialNext.getOrDefault(id,0L)){d.spendKi(15);aerialNext.put(id,seconds+3);p.setVelocity(p.getLocation().getDirection().multiply(2.2));p.getWorld().spawnParticle(Particle.CLOUD,p.getLocation(),16,.4,.4,.4,.06);return true;}p.sendMessage("/aerial launch|pursue|burst|slam");return true;}
  if(cmd.equals("equipment")){if(a.equals("give")&&p.hasPermission("dragonuniverse.admin")&&args.length==2&&ITEMS.containsKey(args[1])){if(!p.getInventory().addItem(item(args[1])).isEmpty())p.sendMessage("Inventory full.");return true;}p.sendMessage("Craft: Dragon Radar (4 iron, 4 redstone, compass); Senzu (2 seeds, emerald); weights (4 iron, leather); armor (7 iron, leather chestplate); Power Pole (2 redstone, stick). Right-click radar or Senzu.");return true;}
  return false;
 }
 public void specialTraining(Player p,String[] args){
  if(!normal(p))return;
  UUID id=p.getUniqueId();var d=plugin.profile(p);String type=args.length==0?"":args[0].toLowerCase(Locale.ROOT);
  if(type.equals("cancel")){if(endTrial(p))p.sendMessage("Training cancelled.");return;}
  if(!RpgRules.TRAINING.containsKey(type)){p.sendMessage("/specialtrain <meditation|gravity|weights|flight> [1|2|3] | cancel. Recovery: "+TrainingRules.recovery(d,System.currentTimeMillis())+"s.");return;}
  int number=1;try{if(args.length>1)number=type.equals("gravity")?GravityRules.parse(args[1]):Integer.parseInt(args[1]);}catch(NumberFormatException ex){number=0;}
  var tier=TrainingRules.tier(number);
  if(tier==null||args.length>2){p.sendMessage(type.equals("gravity")?"Choose gravity intensity 2g, 5g or 10g.":"Choose training difficulty 1, 2 or 3.");return;}
  if(trials.containsKey(id)){p.sendMessage("Finish or cancel your active session first.");return;}
  if(!TrainingRules.eligible(d,type,tier,System.currentTimeMillis())){p.sendMessage(tier.label()+" requires level "+tier.level()+", "+tier.previousSessions()+" prior sessions, base form, no Kaioken and recovery: "+TrainingRules.recovery(d,System.currentTimeMillis())+"s.");return;}
  if(type.equals("weights")&&!is(p.getInventory().getItemInOffHand(),"training_weights")){p.sendMessage("Equip training weights in your offhand first.");return;}
  if(type.equals("gravity")){
   if(!inGravity(p)){p.sendMessage("Visit the configured gravity chamber first.");return;}
   if(!GravityRules.allowed(number,gravityMaximum())){p.sendMessage("That intensity is disabled by staff.");return;}
   if(!p.isOnGround()||!gravityPosture(p)||d.stamina<tier.staminaPerSecond()){p.sendMessage("Stand on the ground with enough stamina before activating gravity.");return;}
  }
  Trial trial=new Trial(type,tier,p.getLocation());
  trial.flightSample=type.equals("flight")&&plugin.isKiFlying(p);
  trials.put(id,trial);
  if(type.equals("gravity")){gravityEffect(p,GravityRules.intensity(number));p.playSound(p.getLocation(),"minecraft:block.beacon.activate",.5f,.65f);}
  p.sendMessage(tier.label()+" training: "+TrainingRules.objective(type,tier));
 }
 public String trainingStatus(Player p){
  Trial t=trials.get(p.getUniqueId());if(t==null)return "";
  int progress=switch(t.type){case "weights"->t.kills;case "flight"->(int)t.distance;default->t.ticks;};
  return (t.type.equals("gravity")?"Gravity "+GravityRules.intensity(t.tier.number()).g()+"g":t.tier.label()+" "+t.type)+" "+Math.min(progress,TrainingRules.goal(t.type,t.tier))+"/"+TrainingRules.goal(t.type,t.tier);
 }
 private boolean endTrial(Player p){Trial t=trials.remove(p.getUniqueId());if(t!=null&&t.type.equals("gravity"))gravityEffect(p,null);return t!=null;}
 public void clearGravityPressure(Player p){gravityEffect(p,null);}
 public void cancelGravity(Player p){if(gravityActive(p))failTrial(p,"flight interrupted gravity training");}
 public void cancelTraining(Player p){failTrial(p,"combat state changed");}
 public void resetFlightSample(Player p){Trial t=trials.get(p.getUniqueId());if(t!=null&&t.type.equals("flight"))t.flightSample=false;}
 public boolean gravityActive(Player p){Trial t=trials.get(p.getUniqueId());return t!=null&&t.type.equals("gravity");}
 private void failTrial(Player p,String reason){if(endTrial(p))p.sendMessage("Training ended: "+reason);}
 public int gravityMaximum(){return GravityRules.maximum(plugin.getConfig().getInt("adventure.gravity-maximum-tier",3));}
 public boolean inGravity(Player p){Location l;try{l=plugin.getConfig().getLocation("adventure.gravity");}catch(IllegalArgumentException ex){return false;}return l!=null&&l.getWorld()==p.getWorld()&&GravityRules.inside(l.distanceSquared(p.getLocation()),plugin.getConfig().getInt("adventure.gravity-radius",8));}
 private boolean gravityPosture(Player p){return !p.isFlying()&&!p.isGliding()&&!p.isInsideVehicle()&&!p.isInWater();}
 private void gravityEffect(Player p,GravityRules.Intensity intensity){
  gravityModifier(p,Attribute.MOVEMENT_SPEED,intensity==null?0:intensity.movement()-1);
  gravityModifier(p,Attribute.JUMP_STRENGTH,intensity==null?0:intensity.jump()-1);
 }
 private void gravityModifier(Player p,Attribute attribute,double amount){
  var value=p.getAttribute(attribute);if(value==null)return;
  var old=value.getModifiers().stream().filter(mod->mod.getKey().equals(gravityPressure)).findFirst().orElse(null);
  if(old!=null&&old.getAmount()==amount)return;
  if(old!=null)value.removeModifier(old);
  if(amount!=0)value.addTransientModifier(new AttributeModifier(gravityPressure,amount,AttributeModifier.Operation.MULTIPLY_SCALAR_1));
 }
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void gravityFlight(PlayerToggleFlightEvent e){resetFlightSample(e.getPlayer());if(e.isFlying()&&gravityActive(e.getPlayer()))failTrial(e.getPlayer(),"flight interrupted gravity training");}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void trainingMode(PlayerGameModeChangeEvent e){failTrial(e.getPlayer(),"game mode changed");}

 private void spawn(Player p,RpgRules.Stage s){UUID id=p.getUniqueId();if(encounters.containsKey(id)||encounters.size()>=12){p.sendMessage("An encounter is active or server encounter cap reached.");return;}Location at=null;for(int i=0;i<8;i++){double angle=i*Math.PI/4;Location candidate=p.getLocation().clone().add(Math.cos(angle)*4,0,Math.sin(angle)*4);if(candidate.getWorld().isChunkLoaded(candidate.getBlockX()>>4,candidate.getBlockZ()>>4)&&candidate.getWorld().getWorldBorder().isInside(candidate)&&candidate.getBlock().isPassable()&&candidate.clone().add(0,1,0).getBlock().isPassable()&&candidate.clone().subtract(0,1,0).getBlock().getType().isSolid()){at=candidate;break;}}if(at==null){p.sendMessage("Find a clear flat area.");return;}Zombie z=at.getWorld().spawn(at,Zombie.class);if(!z.isValid()){p.sendMessage("Boss spawn was blocked by the server.");return;}z.setPersistent(false);z.setRemoveWhenFarAway(true);z.setBaby(false);z.customName(Component.text(s.boss()));z.setCustomNameVisible(true);z.getPersistentDataContainer().set(ownerKey,PersistentDataType.STRING,id.toString());var hp=z.getAttribute(Attribute.MAX_HEALTH);if(hp!=null)hp.setBaseValue(s.health());z.setHealth(z.getMaxHealth());var attack=z.getAttribute(Attribute.ATTACK_DAMAGE);if(attack!=null)attack.setBaseValue(6+difficulty(s));var head=new ItemStack(Material.CARVED_PUMPKIN);var meta=head.getItemMeta();meta.setItemModel(new NamespacedKey(plugin,"boss_"+s.id()));head.setItemMeta(meta);z.getEquipment().setHelmet(head);z.getEquipment().setHelmetDropChance(0);var chest=new ItemStack(Material.LEATHER_CHESTPLATE);var cm=(LeatherArmorMeta)chest.getItemMeta();cm.setColor(Color.fromRGB(s.color()));chest.setItemMeta(cm);z.getEquipment().setChestplate(chest);z.getEquipment().setChestplateDropChance(0);z.setTarget(p);encounters.put(id,new Encounter(z.getUniqueId(),s.id(),seconds+300));p.sendMessage(s.boss()+" has arrived. Five minutes to defeat the boss!");}
 private int difficulty(RpgRules.Stage s){return Math.min(20,s.level()/2);}
 public UUID owner(Entity e){String id=e.getPersistentDataContainer().get(ownerKey,PersistentDataType.STRING);if(id==null)return null;try{return UUID.fromString(id);}catch(IllegalArgumentException ex){return null;}}
 private Entity source(Entity e){return e instanceof Projectile shot&&shot.getShooter() instanceof Entity en?en:e;}
 @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true) public void isolate(EntityDamageByEntityEvent e){Entity from=source(e.getDamager()),to=e.getEntity();UUID a=owner(from),b=owner(to);if(a!=null&&(!a.equals(to.getUniqueId())||!(to instanceof Player p)||!normal(p)))e.setCancelled(true);if(b!=null&&(!b.equals(from.getUniqueId())||!(from instanceof Player p)||!normal(p)))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true) public void protect(EntityDamageEvent e){if(owner(e.getEntity())!=null&&!(e instanceof EntityDamageByEntityEvent))e.setCancelled(true);}
 @EventHandler(ignoreCancelled=true) public void target(EntityTargetLivingEntityEvent e){UUID id=owner(e.getEntity());if(id!=null&&e.getTarget()!=null&&!id.equals(e.getTarget().getUniqueId()))e.setCancelled(true);}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void meditationDamage(EntityDamageEvent e){if(e.getFinalDamage()>0&&e.getEntity() instanceof Player p){Trial t=trials.get(p.getUniqueId());if(t!=null&&t.type.equals("meditation"))failTrial(p,"damage interrupted meditation");}}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void hit(EntityDamageByEntityEvent e){if(e.getFinalDamage()<=0)return;if(!(e.getDamager() instanceof Player p)||!(e.getEntity() instanceof LivingEntity l)||!normal(p)||e.getCause()!=EntityDamageEvent.DamageCause.ENTITY_ATTACK||plugin.isEnergyDamage(p))return;UUID id=p.getUniqueId();lastTarget.put(id,l.getUniqueId());targetUntil.put(id,System.currentTimeMillis()+5000);var d=plugin.profile(p);if(l.getHealth()>e.getFinalDamage()&&plugin.groundSlamHit(p,l))return;if(launcher.getOrDefault(id,0L)>System.currentTimeMillis()&&d.stamina>=15&&seconds>=launchNext.getOrDefault(id,0L)&&l.getHealth()>e.getFinalDamage()){launcher.remove(id);launchNext.put(id,seconds+3);d.stamina-=15;Vector v=p.getLocation().getDirection().multiply(.5);v.setY(.85);Bukkit.getScheduler().runTask(plugin,()->{if(l.isValid()&&!l.isDead()&&normal(p)&&l.getWorld()==p.getWorld())l.setVelocity(v);});}}
 @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true) public void gearDamage(EntityDamageByEntityEvent e){if(e.getEntity() instanceof Player p&&normal(p)&&is(p.getInventory().getChestplate(),"battle_armor"))e.setDamage(e.getDamage()*.90);if(e.getDamager() instanceof Player p&&normal(p)&&!plugin.isEnergyDamage(p)&&is(p.getInventory().getItemInMainHand(),"power_pole"))e.setDamage(e.getDamage()+2);}
 @EventHandler public void death(EntityDeathEvent e){UUID id=owner(e.getEntity());Player p=e.getEntity().getKiller();if(id!=null){e.getDrops().clear();e.setDroppedExp(0);Encounter current=encounters.get(id);if(current!=null&&current.entity.equals(e.getEntity().getUniqueId())){encounters.remove(id);if(p!=null&&id.equals(p.getUniqueId())&&normal(p)&&RpgRules.complete(plugin.profile(p),current.stage)){plugin.saveProfile(p);p.sendMessage("Campaign chapter completed! /campaign");}}return;}if(p==null||!normal(p)||!(e.getEntity() instanceof Monster))return;var d=plugin.profile(p);RpgRules.kill(d);Trial t=trials.get(p.getUniqueId());if(t!=null&&t.type.equals("weights")&&is(p.getInventory().getItemInOffHand(),"training_weights"))t.kills++;}
 @EventHandler public void use(PlayerInteractEvent e){if(e.getAction()==org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK&&e.isCancelled())return;if(e.getHand()!=EquipmentSlot.HAND||!e.getAction().isRightClick())return;Player p=e.getPlayer();var i=e.getItem();if(is(i,"dragon_radar")){e.setCancelled(true);if(!normal(p)||seconds<radarNext.getOrDefault(p.getUniqueId(),0L))return;radarNext.put(p.getUniqueId(),seconds+5);Item nearest=null;double distance=64*64;for(Entity en:p.getNearbyEntities(64,48,64)){if(!(en instanceof Item ball)||plugin.ballNumber(ball.getItemStack())==null)continue;double ds=ball.getLocation().distanceSquared(p.getLocation());if(ds<distance){nearest=ball;distance=ds;}}if(nearest==null)p.sendMessage("Radar: no dropped Dragon Balls within 64 blocks.");else{Location l=nearest.getLocation();p.sendMessage("Radar: star "+plugin.ballNumber(nearest.getItemStack())+" | "+(int)Math.sqrt(distance)+"m | X "+l.getBlockX()+" Y "+l.getBlockY()+" Z "+l.getBlockZ());}}else if(is(i,"senzu")){e.setCancelled(true);if(!normal(p))return;var d=plugin.profile(p);long now=System.currentTimeMillis();if(now-d.lastSenzu<120000){p.sendMessage("Senzu recovery cooldown: 120 seconds.");return;}d.lastSenzu=now;i.setAmount(i.getAmount()-1);p.setHealth(p.getMaxHealth());d.ki=d.maxKi();d.stamina=d.maxStamina();plugin.saveProfile(p);p.sendMessage("Senzu restored your reserves.");}}
 public void tick(){seconds++;for(var entry:new ArrayList<>(encounters.entrySet())){UUID id=entry.getKey();Encounter s=entry.getValue();Player p=Bukkit.getPlayer(id);Entity en=Bukkit.getEntity(s.entity);if(p==null||!normal(p)||!(en instanceof Zombie z)||!z.isValid()||z.getWorld()!=p.getWorld()||z.getLocation().distanceSquared(p.getLocation())>64*64||seconds>=s.expires){end(id);continue;}int phase=z.getHealth()/z.getMaxHealth()<.35?3:z.getHealth()/z.getMaxHealth()<.7?2:1;z.setTarget(p);if(seconds%(phase==3?4:7)==0){Location origin=z.getLocation().clone();z.getWorld().spawnParticle(Particle.END_ROD,origin.add(0,1,0),25,1,1,1,.04);z.getWorld().playSound(origin,Sound.ENTITY_ENDER_DRAGON_GROWL,.5f,1.3f);Bukkit.getScheduler().runTaskLater(plugin,()->{if(encounters.get(id)==s&&normal(p)&&z.isValid()&&z.getWorld()==p.getWorld()&&p.getLocation().distanceSquared(origin)<25&&z.getLocation().distanceSquared(origin)<16)p.damage(4+phase*3,z);},20);}}
 for(var entry:new ArrayList<>(trials.entrySet())){
  UUID id=entry.getKey();Trial t=entry.getValue();Player p=Bukkit.getPlayer(id);
  if(p==null){trials.remove(id);continue;}
  if(!normal(p)||p.getWorld()!=t.origin.getWorld()||++t.ticks>120){failTrial(p,"invalid session or time expired");continue;}
  var d=plugin.profile(p);if(!TrainingRules.eligible(d,t.type,t.tier,System.currentTimeMillis())){failTrial(p,"requirements changed");continue;}
  double step=p.getLocation().distance(t.last);t.last=p.getLocation().clone();boolean done=false;
  switch(t.type){
   case "meditation"->{if(!p.isSneaking()||p.getLocation().distanceSquared(t.origin)>1){failTrial(p,"stay still and sneak");continue;}done=t.ticks>=t.tier.seconds();}
   case "gravity"->{if(!inGravity(p)||!GravityRules.allowed(t.tier.number(),gravityMaximum())||!gravityPosture(p)||d.stamina<t.tier.staminaPerSecond()){failTrial(p,"left chamber, intensity disabled, invalid movement or exhausted stamina");continue;}d.stamina-=t.tier.staminaPerSecond();done=t.ticks>=t.tier.seconds();}
   case "weights"->{if(!is(p.getInventory().getItemInOffHand(),"training_weights")){failTrial(p,"weights removed");continue;}done=t.kills>=t.tier.kills();}
   case "flight"->{boolean flying=plugin.isKiFlying(p);t.distance+=TrainingRules.flightStep(t.flightSample,flying,step);t.flightSample=flying;done=t.distance>=t.tier.distance();}
  }
  if(done){
   endTrial(p);var reward=TrainingRules.complete(d,t.type,t.tier,System.currentTimeMillis());
   if(reward!=null){plugin.refresh(p);p.sendMessage("§a"+t.tier.label()+" "+t.type+" completed! +"+reward.xp()+" XP, +"+reward.tp()+" TP"+(reward.attributeGained()?", +1 "+RpgRules.TRAINING.get(t.type):"")+". Milestones "+reward.milestones()+"/10.");}
  }
 }
 }
 private void end(UUID id){Encounter e=encounters.remove(id);if(e!=null){Entity entity=Bukkit.getEntity(e.entity);if(entity!=null)entity.remove();}}
 public void clear(Player p){UUID id=p.getUniqueId();end(id);endTrial(p);clearGravityPressure(p);radarNext.remove(id);aerialNext.remove(id);launchNext.remove(id);lastTarget.remove(id);targetUntil.remove(id);launcher.remove(id);}
 @EventHandler public void quit(PlayerQuitEvent e){clear(e.getPlayer());}
 @EventHandler public void playerDeath(PlayerDeathEvent e){clear(e.getEntity());}
 @EventHandler public void world(PlayerChangedWorldEvent e){clear(e.getPlayer());}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void teleport(PlayerTeleportEvent e){UUID id=e.getPlayer().getUniqueId();endTrial(e.getPlayer());launcher.remove(id);lastTarget.remove(id);targetUntil.remove(id);plugin.clearGroundSlams(id);}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void entityTeleport(EntityTeleportEvent e){if(!(e.getEntity() instanceof Player))plugin.clearGroundSlams(e.getEntity().getUniqueId());}
 public void shutdown(){for(UUID id:new ArrayList<>(encounters.keySet()))end(id);for(Player p:Bukkit.getOnlinePlayers())clearGravityPressure(p);trials.clear();}
}
