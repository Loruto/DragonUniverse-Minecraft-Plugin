package com.kodari.dragonuniverse.ui;
import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.form.*;
import com.kodari.dragonuniverse.rpg.RpgRules;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import java.util.*;
import java.util.function.Consumer;

/** Server-authoritative menus: slot actions are never read from client item metadata. */
public final class WarriorMenu implements Listener {
 private final DragonUniversePlugin plugin;
 private final Map<UUID,Profile.Race> pendingRace=new HashMap<>();
 public void clear(Player p){pendingRace.remove(p.getUniqueId());}
 public void name(Player p,String name) {
  var d=plugin.profile(p);
  if(CharacterCreation.complete(d)){clear(p);p.sendMessage("Your character already exists.");return;}
  var race=pendingRace.get(p.getUniqueId());
  if(race==null){p.sendMessage("Choose and confirm your race first using /createcharacter.");return;}
  if(!RpgRules.validName(name)){p.sendMessage("Use /name <3-20 character name> (starts with a letter; letters, numbers, spaces, _ or -).");return;}
  if(!canCreate(p,d,race)){p.sendMessage("Character creation requires Survival, your existing race if selected, and no active combat session.");return;}
  if(CharacterCreation.finish(d,race,name,java.util.concurrent.ThreadLocalRandom.current())){
   clear(p);plugin.refresh(p);p.sendMessage("§aCharacter created: "+d.characterName+" | "+d.race+" | Boon: "+d.trait+" | Flaw: "+d.flaw);open(p,"main");
  }
 }
 private boolean canCreate(Player p,Profile d,Profile.Race race){
  return p.getGameMode()==GameMode.SURVIVAL&&!p.isDead()&&!plugin.fusions().active(p)
   &&!plugin.adventures().inDuel(p)&&CharacterCreation.canSelect(d,race);
 }

 public WarriorMenu(DragonUniversePlugin plugin){this.plugin=plugin;}
 private static final class Holder implements InventoryHolder {
  Inventory inventory; final UUID owner; final boolean admin; final Map<Integer,Consumer<Player>> actions=new HashMap<>();
  Holder(Player p,boolean admin){owner=p.getUniqueId();this.admin=admin;}public Inventory getInventory(){return inventory;}
 }
 private Holder page(Player p,String title,boolean admin){
  var h=new Holder(p,admin);h.inventory=Bukkit.createInventory(h,54,Component.text("DU | "+title,NamedTextColor.DARK_GRAY));return h;
 }
 private void frame(Holder h){
  for(int slot:new int[]{0,1,2,3,5,6,7,8,9,17,18,26,27,35,36,44,45,46,47,48,50,51,52,53})
   button(h,slot,Material.GRAY_STAINED_GLASS_PANE," ",null);
 }
 private static Material raceIcon(Profile.Race race){
  return switch(race){case SAIYAN->Material.BLAZE_POWDER;case HUMAN->Material.IRON_SWORD;case NAMEKIAN->Material.EMERALD;case MAJIN->Material.PINK_DYE;case ANDROID->Material.REDSTONE;case FRIEZA->Material.AMETHYST_SHARD;};
 }
 private void raceCard(Holder h,Player p,Profile d,CharacterCreation.RaceCard card){
  boolean allowed=CharacterCreation.canSelect(d,card.race());
  button(h,card.slot(),allowed?raceIcon(card.race()):Material.GRAY_DYE,card.label(),
   allowed?q->open(q,"race_confirm_"+card.race().name().toLowerCase(Locale.ROOT)):null,
   card.passive(),card.forms(),allowed?"Click to review this race":"Locked to your existing race");
 }
 private void characterPage(Holder h,Player p,Profile d){
  frame(h);
  if(CharacterCreation.complete(d)){
   button(h,4,Material.PLAYER_HEAD,d.characterName.isBlank()? "Existing warrior":d.characterName,null,"Your persistent character");
   button(h,20,d.race==null?Material.PLAYER_HEAD:raceIcon(d.race),"Race: "+(d.race==null?"Unassigned":CharacterCreation.card(d.race).label()),null,d.race==null?"Contact an administrator":CharacterCreation.card(d.race).passive());
   button(h,22,Material.LIME_DYE,"Boon: "+d.trait.replace('_',' '),null,"Assigned at character creation");
   button(h,24,Material.RED_DYE,"Flaw: "+d.flaw.replace('_',' '),null,"Assigned at character creation");
   button(h,31,Material.EXPERIENCE_BOTTLE,"Level "+d.level(),null,"Attribute points: "+d.points);
   back(h,"main");return;
  }
  button(h,4,Material.NETHER_STAR,"Choose your origin",null,"Step 1 of 2 — select a race","Then confirm and enter /name <name>","One random boon and flaw; no rerolls.");
  for(var card:CharacterCreation.CARDS)raceCard(h,p,d,card);
  var pending=pendingRace.get(p.getUniqueId());
  if(pending!=null)button(h,40,Material.WRITABLE_BOOK,"Confirmed: "+CharacterCreation.card(pending).label(),q->{q.closeInventory();q.sendMessage("§6Type /name <your character name> to finish creation.");},"Step 2 of 2 — choose your name");
  button(h,49,Material.BARRIER,"Close",Player::closeInventory,"Return with /createcharacter");
 }
 private void confirmRacePage(Holder h,Player p,Profile d,Profile.Race race){
  frame(h);
  var card=CharacterCreation.card(race);
  button(h,4,Material.NETHER_STAR,"Confirm your origin",null,"Race is permanent after naming");
  button(h,22,raceIcon(race),card.label(),null,card.passive(),card.forms(),"One random boon and flaw at creation.");
  boolean allowed=canCreate(p,d,race);
  button(h,30,allowed?Material.LIME_DYE:Material.GRAY_DYE,allowed?"Confirm "+card.label():"Cannot select this race",allowed?q->{
   if(!canCreate(q,plugin.profile(q),race)){q.sendMessage("Character creation is no longer available.");open(q,"character");return;}
   pendingRace.put(q.getUniqueId(),race);q.closeInventory();q.sendMessage("§6Race confirmed: "+card.label()+". §fType /name <your character name> in chat to finish creation.");
  }:null,"No character data is changed until you enter a valid name.");
  go(h,32,Material.RED_DYE,"Choose another race","character");back(h,"character");
 }
 private void button(Holder h,int slot,Material m,String name,Consumer<Player> action,String... lore){var i=new ItemStack(m);var meta=i.getItemMeta();meta.displayName(Component.text(name,NamedTextColor.GOLD));meta.lore(Arrays.stream(lore).map(s->(Component)net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize("§7"+s)).toList());i.setItemMeta(meta);h.inventory.setItem(slot,i);if(action!=null)h.actions.put(slot,action);}
 private void go(Holder h,int slot,Material m,String name,String page,String... lore){button(h,slot,m,name,p->open(p,page),lore);}
 private void cmd(Holder h,int slot,Material m,String name,String command,String... lore){button(h,slot,m,name,p->{p.closeInventory();p.performCommand(command);},lore);}
 private void back(Holder h,String page){go(h,49,Material.ARROW,"Back",page);}
 private void formPage(Holder h,Player p,Profile d){
  frame(h);
  button(h,4,Material.NETHER_STAR,"Transformation tree",null,"Active: "+Kaioken.label(d),"Ki: "+d.kiLabel(),"Saiyan path: "+d.saiyanPath,"Green = unlocked | gold = choose | red = excluded");
  cmd(h,10,Material.MILK_BUCKET,"Base Form","transform base",ProgressionView.bar(d.mastery.getOrDefault("base",0),100),"Returns to base and disables Kaioken.");
  if(d.race==Profile.Race.SAIYAN){
   button(h,14,Material.ORANGE_STAINED_GLASS_PANE,"Primal path",null,"SSJ3 -> SSJ4");
   button(h,31,Material.LIGHT_BLUE_STAINED_GLASS_PANE,"Divine path",null,"SSJ3 -> God -> Blue","Mutually exclusive with SSJ4.");
  }
  for(var node:ProgressionView.nodes(d)){
   String id=node.id();
   var state=ProgressionView.state(d,id);
   Material icon=switch(state){case ACTIVE->Material.ENCHANTED_GOLDEN_APPLE;case UNLOCKED->Material.LIME_DYE;case CHOICE->Material.GOLD_INGOT;case EXCLUDED->Material.RED_DYE;case LOCKED->Material.GRAY_DYE;};
   var lore=new ArrayList<String>();
   lore.add(state.toString());
   lore.add("Mastery: "+ProgressionView.bar(d.mastery.getOrDefault(id,0),100));
   lore.add("Power multiplier: x"+Forms.ALL.get(id).multiplier());
   lore.addAll(ProgressionView.requirements(d,id));
   if(state==ProgressionView.State.CHOICE)lore.add("Click to review the permanent choice.");
   else if(state==ProgressionView.State.UNLOCKED)lore.add("Click to activate (20 Ki; Androids free).");
   Consumer<Player> action=null;
   if(state==ProgressionView.State.CHOICE)action=q->open(q,"confirm_"+id);
   if(state==ProgressionView.State.UNLOCKED)action=q->{q.closeInventory();q.performCommand("transform "+id);};
   button(h,node.slot(),icon,ProgressionView.label(id),action,lore.toArray(String[]::new));
  }
  go(h,16,Material.REDSTONE,"Kaioken","kaioken","Independent technique; stacks except with Ultra Instinct.");
  go(h,46,Material.ENCHANTED_BOOK,"Mastery","mastery","View form and technique training.");
  back(h,"main");
 }
 private void confirmPath(Holder h,Profile d,String id){
  frame(h);
  boolean primal=id.equals("super_saiyan_4");
  button(h,4,Material.NETHER_STAR,"Permanent Saiyan path",null,"This choice cannot be undone through normal progression.");
  button(h,20,Material.LIME_DYE,primal?"Unlock Primal: SSJ4":"Unlock Divine: God / Blue",null,"SSJ3 mastery: "+ProgressionView.bar(d.mastery.getOrDefault("super_saiyan_3",0),100));
  button(h,24,Material.RED_DYE,primal?"Lose access to God and Blue":"Lose access to SSJ4",null,"Kaioken and Ultra Instinct remain independent.");
  if(Forms.canChoose(d,id))button(h,31,Material.GOLD_INGOT,"Confirm permanent path",q->{
   if(Forms.canChoose(plugin.profile(q),id))q.performCommand("transform choose "+id);
   open(q,"forms");
  },"Choose "+(primal?"Primal":"Divine"));
  else button(h,31,Material.GRAY_DYE,"Choice unavailable",null,Forms.requirements(d,id));
  back(h,"forms");
 }
 private void masteryPage(Holder h,Profile d,boolean techniques){
  frame(h);
  if(techniques){
   button(h,4,Material.NETHER_STAR,"Technique mastery",null,"Use attacks against hostile mobs to train them.");
   int[] slots={10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29};
   for(int i=0;i<TechniqueMenu.IDS.size();i++){
    String id=TechniqueMenu.IDS.get(i);
    boolean known=com.kodari.dragonuniverse.combat.TechniqueProgression.unlocked(d,id);
    button(h,slots[i],known?Material.FIRE_CHARGE:Material.GRAY_DYE,TechniqueMenu.NAMES.get(i),null,
     "Mastery: "+ProgressionView.bar(d.techniqueMastery.getOrDefault(id,0),100),
     com.kodari.dragonuniverse.combat.TechniqueProgression.requirements(d,id));
   }
   go(h,40,Material.ENCHANTED_BOOK,"Form mastery","mastery");
  }else{
   button(h,4,Material.NETHER_STAR,"Form mastery",null,"Train by fighting hostile mobs in the relevant form.");
   button(h,10,Material.BOOK,"Base Form",null,ProgressionView.bar(d.mastery.getOrDefault("base",0),100));
   for(var node:ProgressionView.nodes(d)){
    String id=node.id();
    button(h,node.slot(),Material.BOOK,ProgressionView.label(id),null,ProgressionView.bar(d.mastery.getOrDefault(id,0),100),ProgressionView.state(d,id).toString());
   }
   button(h,16,Material.REDSTONE,"Kaioken mastery",null,ProgressionView.bar(d.mastery.getOrDefault("kaioken",0),100));
   button(h,34,Material.SHIELD,"Instinct training",null,ProgressionView.bar(d.mastery.getOrDefault("instinct",0),30),"Perfect guard in unboosted base against hostile mobs.");
   go(h,46,Material.FIRE_CHARGE,"Technique mastery","technique_mastery");
  }
  back(h,"main");
 }
 private void kaiokenPage(Holder h,Profile d){
  frame(h);
  button(h,4,Material.NETHER_STAR,"Kaioken",null,"Mastery: "+ProgressionView.bar(d.mastery.getOrDefault("kaioken",0),100),"Body strain: "+ProgressionView.bar(d.strain,100),"Requires 20% base mastery to unlock normally.");
  int k=11;
  for(int tier:Kaioken.TIERS){
   var info=Kaioken.tier(tier);
   String status=ProgressionView.kaiokenStatus(d,tier);
   boolean unlocked=status.equals("UNLOCKED");
   button(h,k++,unlocked?Material.REDSTONE:status.equals("ACTIVE")?Material.ENCHANTED_GOLDEN_APPLE:Material.GRAY_DYE,"Kaioken x"+tier,
    unlocked?q->{q.closeInventory();q.performCommand("kaioken "+tier);}:null,
    status,"Required Kaioken mastery: "+(info.mastery()==0?"0% (base unlock required)":ProgressionView.bar(d.mastery.getOrDefault("kaioken",0),info.mastery())),
    "Power multiplier: x"+info.multiplier(),d.infiniteKi()?"Ki drain: none":"Base Ki drain: "+info.ki(),
    "Base stamina drain: "+info.stamina(),"Health and body strain increase at higher tiers.");
  }
  cmd(h,31,Material.MILK_BUCKET,"Disable Kaioken","kaioken off");
  back(h,"forms");
 }
 public void open(Player p,String screen){if(p.isDead()||plugin.fusions().active(p))return;boolean admin=screen.startsWith("admin");if(admin&&!p.hasPermission("dragonuniverse.admin"))return;var d=plugin.profile(p);if(!admin&&screen.equals("main")&&(d.race==null||d.characterName.isBlank())){open(p,"character");return;}String title=screen.equals("character")?(CharacterCreation.complete(d)?"Warrior profile":"Character creation"):screen.startsWith("race_confirm_")?"Confirm race":screen.replace('_',' ');
 var h=page(p,title,admin);
 if(screen.startsWith("race_confirm_")){
  try{var race=Profile.Race.valueOf(screen.substring("race_confirm_".length()).toUpperCase(Locale.ROOT));confirmRacePage(h,p,d,race);p.openInventory(h.inventory);}catch(IllegalArgumentException ex){open(p,"character");}return;
 }
 switch(screen){
 case "main" -> {button(h,4,Material.NETHER_STAR,"Warrior profile",null,"Level "+d.level(),"Race: "+d.race,"Power: "+(long)d.power());go(h,10,Material.PLAYER_HEAD,"Character","character");cmd(h,11,Material.IRON_SWORD,"Attributes","stats");go(h,12,Material.BLAZE_POWDER,"Transformations","forms");cmd(h,13,Material.FIRE_CHARGE,"Techniques","techniques");go(h,14,Material.BOOK,"Training","training");go(h,15,Material.WRITABLE_BOOK,"Story campaign","story");go(h,16,Material.GOLD_NUGGET,"Dragon Balls","wishes");go(h,20,Material.ENDER_PEARL,"Fusion","fusion");go(h,21,Material.COMPASS,"Planets","planets");go(h,22,Material.GOLDEN_SWORD,"Tournaments","tournament");go(h,23,Material.REDSTONE,"Power & combat","power");go(h,24,Material.ENCHANTED_BOOK,"Mastery","mastery");cmd(h,31,Material.CHEST,"Equipment recipes","equipment");go(h,30,Material.EXPERIENCE_BOTTLE,"Progression","progression");cmd(h,32,Material.WRITTEN_BOOK,"Warrior guide","tutorial","Learn how to play DragonUniverse");if(p.hasPermission("dragonuniverse.admin"))go(h,40,Material.COMMAND_BLOCK,"Administration","admin");}
 case "character" -> characterPage(h,p,d);
 case "progression" -> {button(h,4,Material.EXPERIENCE_BOTTLE,"Level "+d.level(),null,"XP: "+com.kodari.dragonuniverse.character.Stats.xpIntoLevel(d.xp)+" / "+com.kodari.dragonuniverse.character.Stats.xpForNext(d.xp),"Attribute points: "+d.points,"Saiyan path: "+d.saiyanPath);go(h,20,Material.BLAZE_POWDER,"Transformation requirements","forms");go(h,21,Material.BOOK,"Mastery progress","mastery");go(h,33,Material.ENCHANTED_BOOK,"Technique mastery","technique_mastery");cmd(h,22,Material.FIRE_CHARGE,"Technique requirements","techniques");go(h,23,Material.WRITABLE_BOOK,"Campaign progress","story");go(h,24,Material.IRON_BLOCK,"Training progress","training");cmd(h,31,Material.WRITTEN_BOOK,"Warrior guide","tutorial","Tutorial and command reference");back(h,"main");}
 case "forms" -> formPage(h,p,d);
 case "confirm_super_saiyan_4","confirm_super_saiyan_god" -> confirmPath(h,d,screen.substring(8));
 case "kaioken" -> kaiokenPage(h,d);
 case "training" -> {int k=10;for(String t:new TreeSet<>(RpgRules.TRAINING.keySet()))cmd(h,k++,Material.BOOK,t,"specialtrain "+t,"Completed: "+d.specialTraining.getOrDefault(t,0)+"/10");cmd(h,20,Material.EXPERIENCE_BOTTLE,"Claim combat training","training claim",d.trainingKills+"/5 kills");cmd(h,21,Material.IRON_BLOCK,"Gravity session","training gravity");cmd(h,22,Material.BARRIER,"Cancel session","specialtrain cancel");back(h,"main");}
 case "story" -> {var stage=RpgRules.stage(d);button(h,13,Material.WRITABLE_BOOK,stage==null?"Campaign complete":stage.saga(),null,stage==null?"All encounters completed":stage.boss()+" | Level "+d.level()+"/"+stage.level()+" | Kills "+d.campaignKills+"/"+stage.kills());cmd(h,21,Material.IRON_SWORD,"Fight boss","campaign fight");cmd(h,23,Material.BARRIER,"Abandon encounter","campaign abandon");back(h,"main");}
 case "wishes" -> {cmd(h,13,Material.COMPASS,"Check collected stars","dragonball");cmd(h,20,Material.NETHER_STAR,"Unlock potential","dragonball wish potential");cmd(h,22,Material.GOLDEN_APPLE,"Restoration","dragonball wish restore");cmd(h,24,Material.EXPERIENCE_BOTTLE,"Experience","dragonball wish training");back(h,"main");}
 case "fusion" -> {go(h,20,Material.FEATHER,"Dance partner","dance");go(h,22,Material.GOLD_NUGGET,"Potara partner","potara");go(h,24,Material.LIME_DYE,"Accept invitation","accept");back(h,"main");}
 case "dance","potara","accept" -> {int k=9;for(Player q:Bukkit.getOnlinePlayers()){if(k>=45)break;if(q==p||q.getWorld()!=p.getWorld()||q.getLocation().distanceSquared(p.getLocation())>9)continue;cmd(h,k++,Material.PLAYER_HEAD,q.getName(),screen.equals("accept")?"fusion accept "+q.getName():"fusion invite "+q.getName()+" "+screen);}back(h,"fusion");}
 case "planets" -> {var section=plugin.getConfig().getConfigurationSection("adventure.planets");int k=9;if(section!=null)for(String id:section.getKeys(false)){if(k>=45)break;cmd(h,k++,Material.ENDER_PEARL,id,"planet "+id);}back(h,"main");}
 case "tournament" -> {cmd(h,20,Material.GOLDEN_SWORD,"Join tournament","tournament join");cmd(h,22,Material.BOOK,"Status","tournament status");cmd(h,24,Material.BARRIER,"Leave","tournament leave");back(h,"main");}
 case "power" -> {int k=9;for(int n=10;n<=100;n+=10)cmd(h,k++,Material.REDSTONE,"Release "+n+"%","power "+n);cmd(h,23,Material.FEATHER,"Toggle flight","kifly");cmd(h,24,Material.BLAZE_POWDER,d.infiniteKi()?"Infinite Ki":"Charge Ki","ki charge");cmd(h,25,Material.IRON_SWORD,"Aerial launch","aerial launch");back(h,"main");}
 case "mastery","technique_mastery" -> masteryPage(h,d,screen.equals("technique_mastery"));
 case "admin" -> {go(h,10,Material.TNT,"Terrain settings","admin_terrain");go(h,12,Material.REDSTONE,"Performance","admin_performance");go(h,14,Material.PLAYER_HEAD,"Manage players","admin_players");cmd(h,20,Material.ZOMBIE_HEAD,"Spawn boss","duadmin spawnboss");cmd(h,22,Material.BOOK,"Spawn master","duadmin spawnmaster");cmd(h,24,Material.IRON_BLOCK,"Set gravity room","duadmin setgravity");back(h,"main");}
 case "admin_terrain" -> {var c=plugin.getConfig();cmd(h,13,Material.TNT,"Terrain: "+c.getBoolean("terrain.enabled"),"duadmin terrain global "+(c.getBoolean("terrain.enabled")?"off":"on"));int k=19;for(int radius=1;radius<=5;radius++)cmd(h,k++,Material.STONE,"Radius "+radius,"duadmin terrain radius "+radius);cmd(h,30,Material.GRASS_BLOCK,"Enable current world","duadmin terrain world "+p.getWorld().getName()+" on");cmd(h,32,Material.BARRIER,"Exclude current world","duadmin terrain world "+p.getWorld().getName()+" off");back(h,"admin");}
 case "admin_performance" -> {int k=20;for(String quality:List.of("low","balanced","high"))button(h,k++,Material.REDSTONE,quality,q->{var c=plugin.getConfig();int interval=quality.equals("low")?20:quality.equals("high")?4:8;c.set("visual.aura-interval",interval);c.set("visual.aura-particles",quality.equals("low")?2:quality.equals("high")?6:4);c.set("combat.trail-interval",quality.equals("low")?3:quality.equals("high")?1:2);c.set("combat.max-shots",quality.equals("low")?16:quality.equals("high")?48:24);plugin.saveConfig();open(q,"admin_performance");});back(h,"admin");}
 case "admin_players" -> {int k=9;for(Player q:Bukkit.getOnlinePlayers()){if(k>=45)break;String name=q.getName();button(h,k++,Material.PLAYER_HEAD,name,x->open(x,"admin_target_"+name));}back(h,"admin");}
 default -> {if(screen.startsWith("admin_target_")){String name=screen.substring("admin_target_".length());if(Bukkit.getPlayerExact(name)==null)return;cmd(h,10,Material.BOOK,"Inspect","duadmin inspect "+name);cmd(h,11,Material.GOLDEN_APPLE,"Restore","duadmin restore "+name);cmd(h,12,Material.EXPERIENCE_BOTTLE,"Give 100 XP","duadmin xp "+name+" 100");cmd(h,13,Material.NETHER_STAR,"Give 10 points","duadmin points "+name+" 10");int k=19;for(String f:new TreeSet<>(Forms.ALL.keySet()))cmd(h,k++,Material.BLAZE_POWDER,"Force "+f,"duadmin transform "+name+" "+f);cmd(h,40,Material.MILK_BUCKET,"Force base","duadmin transform "+name+" base");back(h,"admin_players");}else return;}
 }
 p.openInventory(h.inventory);
 }
 @EventHandler public void click(InventoryClickEvent e){if(!(e.getView().getTopInventory().getHolder() instanceof Holder h))return;e.setCancelled(true);if(!(e.getWhoClicked() instanceof Player p)||!h.owner.equals(p.getUniqueId())||!e.isLeftClick()||p.isDead()||plugin.fusions().active(p)||h.admin&&!p.hasPermission("dragonuniverse.admin"))return;var action=h.actions.get(e.getRawSlot());if(action!=null)Bukkit.getScheduler().runTask(plugin,()->{if(p.isOnline()&&!p.isDead()&&!plugin.fusions().active(p)&&(!h.admin||p.hasPermission("dragonuniverse.admin"))&&p.getOpenInventory().getTopInventory().getHolder()==h)action.accept(p);});}
 @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Holder)e.setCancelled(true);}
}
