package com.kodari.dragonuniverse.ui;
import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.character.Stats;
import com.kodari.dragonuniverse.character.RaceProgression;
import com.kodari.dragonuniverse.character.RacialSkills;
import com.kodari.dragonuniverse.character.RacialLegacies;
import com.kodari.dragonuniverse.combat.TechniqueProgression;
import com.kodari.dragonuniverse.form.*;
import com.kodari.dragonuniverse.rpg.RpgRules;
import com.kodari.dragonuniverse.rpg.TrainingRules;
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
   clear(p);plugin.refresh(p);p.sendMessage("§aCharacter created: "+d.fullName()+" ["+d.surnameRarity+"] | "+d.race+" | Boon: "+d.trait+" | Flaw: "+d.flaw);open(p,"main");
  }
 }
 private boolean canCreate(Player p,Profile d,Profile.Race race){
  return p.getGameMode()==GameMode.SURVIVAL&&!p.isDead()&&!plugin.fusions().active(p)
   &&!plugin.adventures().inDuel(p)&&CharacterCreation.canSelect(d,race);
 }

 public WarriorMenu(DragonUniversePlugin plugin){this.plugin=plugin;}
 private static final class Holder implements InventoryHolder {
  Inventory inventory; final UUID owner; final boolean admin; final boolean packed; final boolean menuArt; final Map<Integer,Consumer<Player>> actions=new HashMap<>();
  Holder(Player p,boolean admin,boolean packed,boolean menuArt){owner=p.getUniqueId();this.admin=admin;this.packed=packed;this.menuArt=menuArt;}public Inventory getInventory(){return inventory;}
 }
 private Holder page(Player p,String title,boolean admin){
  var h=new Holder(p,admin,plugin.hasPack(p),plugin.hasMenuPack(p));h.inventory=Bukkit.createInventory(h,54,Component.text("DU | "+title,NamedTextColor.DARK_GRAY));return h;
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
   button(h,4,Material.PLAYER_HEAD,d.characterName.isBlank()? "Existing warrior":d.fullName(),null,"Surname rarity: "+d.surnameRarity,"Your persistent character");
   button(h,20,d.race==null?Material.PLAYER_HEAD:raceIcon(d.race),"Race: "+(d.race==null?"Unassigned":CharacterCreation.card(d.race).label()),null,d.race==null?"Contact an administrator":CharacterCreation.card(d.race).passive());
   button(h,22,Material.LIME_DYE,"Boon: "+d.trait.replace('_',' '),null,"Assigned at character creation");
   button(h,24,Material.RED_DYE,"Flaw: "+d.flaw.replace('_',' '),null,"Assigned at character creation");
   button(h,31,Material.EXPERIENCE_BOTTLE,"Level "+d.level(),null,"Attribute points: "+d.points);
   go(h,40,Material.NETHER_STAR,"Racial advancement","racial","Rank "+RaceProgression.rank(d)+"/3");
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
 private void button(Holder h,int slot,Material m,String name,Consumer<Player> action,String... lore){var i=new ItemStack(m);var meta=i.getItemMeta();meta.displayName(Component.text(name,NamedTextColor.GOLD));meta.lore(Arrays.stream(lore).map(s->(Component)net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize("§7"+s)).toList());i.setItemMeta(meta);h.inventory.setItem(slot,i);if(action!=null)h.actions.put(slot,action);else h.actions.remove(slot);}
 private void go(Holder h,int slot,Material m,String name,String page,String... lore){button(h,slot,m,name,p->open(p,page),lore);}
 private void cmd(Holder h,int slot,Material m,String name,String command,String... lore){button(h,slot,m,name,p->{p.closeInventory();p.performCommand(command);},lore);}
 private void back(Holder h,String page){go(h,49,Material.ARROW,"Back",page);}
 private void icon(Holder h,int slot,String model){
  if(model.startsWith("menu_")?!h.menuArt:!h.packed)return;
  var item=h.inventory.getItem(slot);
  if(item==null)return;
  var meta=item.getItemMeta();
  meta.setItemModel(new NamespacedKey(plugin,model));item.setItemMeta(meta);h.inventory.setItem(slot,item);
 }
 private void adminAction(Holder h,int slot,Material material,String label,String command,String page,String... lore){
  button(h,slot,material,label,q->{if(!q.hasPermission("dragonuniverse.admin"))return;q.performCommand("duadmin "+command);open(q,page);},lore);
 }
 private void adminHome(Holder h,Player p){
  frame(h);var c=plugin.getConfig();
  button(h,4,Material.COMMAND_BLOCK,"Administration",null,"Online players: "+Bukkit.getOnlinePlayers().size(),"Permanent terrain changes: "+c.getBoolean("terrain.enabled"));icon(h,4,"menu_admin");
  go(h,10,Material.TNT,"Terrain control","admin_terrain","Global, world and ability settings");
  go(h,12,Material.REDSTONE,"Performance","admin_performance","Visual and projectile budgets");icon(h,12,"menu_settings");
  go(h,14,Material.PLAYER_HEAD,"Manage players","admin_players","Inspect, restore and force forms");
  go(h,16,Material.FIRE_CHARGE,"Ability terrain settings","admin_terrain_abilities");
  go(h,38,Material.TOTEM_OF_UNDYING,"Lives & permanent death","admin_lives","Mode: "+plugin.lives().mode());
  cmd(h,20,Material.ZOMBIE_HEAD,"Spawn boss","duadmin spawnboss");
  go(h,22,Material.BOOK,"Place martial arts masters","admin_masters");
  go(h,24,Material.IRON_BLOCK,"Gravity chamber settings","admin_gravity");
  cmd(h,28,Material.COMPASS,"Set arena A here","duadmin setarena a");
  cmd(h,30,Material.COMPASS,"Set arena B here","duadmin setarena b");
  cmd(h,32,Material.BOOK,"All staff commands","duadmin help");
  button(h,34,Material.PAPER,"Planet locations",null,"/duadmin setplanet <id> at your current position");
  back(h,"main");
 }
 private void adminGravity(Holder h){
  frame(h);var c=plugin.getConfig();var max=com.kodari.dragonuniverse.rpg.GravityRules.intensity(plugin.gravityMaximum());
  button(h,4,Material.IRON_BLOCK,"Gravity chamber",null,"Configured: "+c.isSet("adventure.gravity"),"Radius: "+com.kodari.dragonuniverse.rpg.GravityRules.radius(c.getInt("adventure.gravity-radius",8))+" blocks","Maximum: "+max.g()+"g");
  cmd(h,13,Material.COMPASS,"Set chamber here","duadmin setgravity");
  int i=19;for(int radius:new int[]{4,8,12,16,24,32})adminAction(h,i++,Material.IRON_BLOCK,"Set radius "+radius,"gravityradius "+radius,"admin_gravity");
  for(int tier=1;tier<=3;tier++){var intensity=com.kodari.dragonuniverse.rpg.GravityRules.intensity(tier);adminAction(h,29+(tier-1)*2,Material.REDSTONE,"Allow up to "+intensity.g()+"g","gravitymax "+intensity.g()+"g","admin_gravity");}
  back(h,"admin");
 }
 private void adminMasters(Holder h){
  frame(h);button(h,4,Material.BOOK,"Martial arts masters",null,"Spawn at your current position.","Specialists have unique curricula and reduced lesson costs.");
  int[] slots={11,13,15,29,31,33};int i=0;
  for(var school:com.kodari.dragonuniverse.rpg.MasterLessons.School.values()){
   cmd(h,slots[i++],Material.VILLAGER_SPAWN_EGG,school.label(),"duadmin spawnmaster "+school.id(),school.syllabus().size()+" techniques","Click to place this master");
  }
  back(h,"admin");
 }
 private void adminLives(Holder h){
  frame(h);var system=plugin.lives();String page="admin_lives";
  button(h,4,Material.TOTEM_OF_UNDYING,"Permanent death",null,system.mode()==com.kodari.dragonuniverse.character.LifeRules.Mode.OFF?"PD OFF... You can rest, for now...":"PD ON | One life.","Normal: unlimited lives. PD: one life.","Death or disconnect during PD wipes characters.");
  adminAction(h,11,Material.LIME_DYE,"Disable PD","pd off",page);
  go(h,15,Material.WITHER_SKELETON_SKULL,"Review enabling PD","admin_lives_confirm","One life for completed characters.");
  go(h,40,Material.PLAYER_HEAD,"Player management","admin_players","Void unfair deaths even after a new character.","/duadmin pd void <player> <reason>");
  back(h,"admin");
 }
 private void adminLifeConfirm(Holder h){
  frame(h);button(h,4,Material.WITHER_SKELETON_SKULL,"Confirm permanent death",null,"One life. Death, logout, kicks and timeouts count.","Death wipes profile, inventory and ender chest.","No extra lives or ordinary revival.");
  adminAction(h,22,Material.RED_DYE,"Enable permanent death","pd on","admin_lives");
  back(h,"admin_lives");
 }
 private void adminTerrain(Holder h,Player p){
  frame(h);var c=plugin.getConfig();String page="admin_terrain";
  boolean enabled=c.getBoolean("terrain.enabled");
  button(h,4,Material.TNT,"Permanent terrain destruction",null,"No automatic restoration","Global: "+enabled,"Radius: "+c.getInt("terrain.radius"),"Blocks per impact: "+c.getInt("terrain.max-per-impact"),"Blocks per tick: "+c.getInt("terrain.max-per-tick"));
  adminAction(h,10,enabled?Material.LIME_DYE:Material.RED_DYE,enabled?"Disable globally":"Enable globally","terrain global "+(enabled?"off":"on"),page);
  String world=p.getWorld().getName();boolean all=c.getBoolean("terrain.all-worlds",true);
  boolean worldAllowed=all?!c.getStringList("terrain.excluded-worlds").contains(world):c.getStringList("terrain.worlds").contains(world);
  button(h,12,Material.GRASS_BLOCK,"Current world: "+world,null,"Terrain allowed: "+worldAllowed);
  // Commands tokenize on spaces; never pass a world name that could change the argument structure.
  if(!world.chars().anyMatch(Character::isWhitespace)){
   adminAction(h,13,Material.LIME_DYE,"Allow current world","terrain world "+world+" on",page);
   adminAction(h,14,Material.RED_DYE,"Exclude current world","terrain world "+world+" off",page);
  }
  int k=19;for(int n:new int[]{0,1,2,3,4,5,8})adminAction(h,k++,Material.STONE,"Radius "+n,"terrain radius "+n,page);
  k=28;for(int n:new int[]{0,8,16,24,32,64})adminAction(h,k++,Material.COBBLESTONE,"Blocks per impact "+n,"terrain limit "+n,page);
  k=37;for(int n:new int[]{0,8,16,24,32,64})adminAction(h,k++,Material.REDSTONE,"Blocks per tick "+n,"terrain budget "+n,page);
  go(h,46,Material.FIRE_CHARGE,"Per-ability terrain settings","admin_terrain_abilities");back(h,"admin");
 }
 private void adminTerrainAbilities(Holder h){
  frame(h);button(h,4,Material.TNT,"Terrain per technique",null,"Click to toggle the effective per-ability setting.","Global and world controls still apply.");
  int[] slots={10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29};
  for(int i=0;i<TechniqueMenu.IDS.size();i++){
   String id=TechniqueMenu.IDS.get(i);
   // Use the effective default from the terrain implementation, not a generic enabled assumption.
   boolean enabled=plugin.getConfig().getBoolean("terrain.abilities."+id,true);
   adminAction(h,slots[i],enabled?Material.LIME_DYE:Material.RED_DYE,TechniqueMenu.NAMES.get(i)+": "+enabled,"terrain ability "+id+" "+(enabled?"off":"on"),"admin_terrain_abilities");
  }
  boolean slam=plugin.getConfig().getBoolean("terrain.abilities.groundslam",true);
  adminAction(h,31,slam?Material.LIME_DYE:Material.RED_DYE,"Ground slam: "+slam,"terrain ability groundslam "+(slam?"off":"on"),"admin_terrain_abilities");
  back(h,"admin_terrain");
 }
 private void adminPlayers(Holder h,int requestedPage){
  frame(h);var players=Bukkit.getOnlinePlayers().stream().sorted(Comparator.comparing(Player::getName,String.CASE_INSENSITIVE_ORDER)).toList();
  int pages=Math.max(1,(players.size()+27)/28),page=Math.max(0,Math.min(pages-1,requestedPage));
  button(h,4,Material.PLAYER_HEAD,"Online players",null,"Page "+(page+1)+"/"+pages,"Select a player to manage.");
  int index=page*28;
  for(int row=1;row<=4;row++)for(int col=1;col<=7&&index<players.size();col++){
   Player target=players.get(index++);String name=target.getName();var profile=plugin.profile(target);
   button(h,row*9+col,Material.PLAYER_HEAD,name,q->open(q,"admin_target_"+name),"Level "+profile.level(),"Race: "+profile.race);
  }
  if(page>0)go(h,46,Material.ARROW,"Previous page","admin_players_"+(page-1));
  if(page+1<pages)go(h,52,Material.ARROW,"Next page","admin_players_"+(page+1));
  back(h,"admin");
 }
 private void trainingPage(Holder h,Player p,Profile d){
  frame(h);button(h,4,Material.BOOK,"Training disciplines",null,"TP: "+d.trainingPoints,"Recovery: "+TrainingRules.recovery(d,System.currentTimeMillis())+"s","First 10 sessions per discipline can award attributes.","Repeat sessions continue to earn XP and TP.");
  String[] types={"meditation","gravity","weights","flight"};
  Material[] icons={Material.AMETHYST_SHARD,Material.IRON_BLOCK,Material.IRON_INGOT,Material.FEATHER};
  for(int row=0;row<types.length;row++){
   String type=types[row];int slot=10+row*9;
   button(h,slot,icons[row],type,null,"Milestones: "+TrainingRules.milestones(d,type)+"/10","Attribute: "+RpgRules.TRAINING.get(type));
   for(var tier:TrainingRules.TIERS){
    boolean unlocked=TrainingRules.unlocked(d,type,tier)&&(!type.equals("gravity")||tier.number()<=plugin.gravityMaximum());
    String label=type.equals("gravity")?com.kodari.dragonuniverse.rpg.GravityRules.intensity(tier.number()).g()+"g":tier.label();
    String[] lore={TrainingRules.objective(type,tier),"Level "+tier.level()+" | prior sessions "+tier.previousSessions(),"Base rewards: "+tier.xp()+" XP / "+tier.tp()+" TP",unlocked?"Click to begin":"Requirements not met"};
    if(unlocked)cmd(h,slot+tier.number(),icons[row],label,"specialtrain "+type+" "+tier.number(),lore);
    else button(h,slot+tier.number(),Material.GRAY_DYE,label,null,lore);
   }
  }
  cmd(h,16,Material.EXPERIENCE_BOTTLE,"Claim combat challenge","training claim",d.trainingKills+"/5 kills");
  cmd(h,43,Material.BOOK,"Martial arts schools","training masters","Find different masters to learn specialized techniques.");
  button(h,25,Material.PAPER,"Gravity chamber",null,plugin.inGravity(p)?"Inside chamber":"Visit the chamber to begin","Maximum: "+com.kodari.dragonuniverse.rpg.GravityRules.intensity(plugin.gravityMaximum()).g()+"g");
  cmd(h,42,Material.BARRIER,"Cancel session","specialtrain cancel");
  button(h,34,Material.PAPER,"Active session",null,plugin.trainingStatus(p).isBlank()?"None":plugin.trainingStatus(p));
  back(h,"main");
 }
 private void mainPage(Holder h,Player p,Profile d){
  frame(h);
  button(h,1,Material.EXPERIENCE_BOTTLE,"Level "+d.level(),null,
   "XP: "+ProgressionView.bar(Stats.xpIntoLevel(d.xp),Stats.xpForNext(d.xp)),
   "Attribute points: "+d.points);
  button(h,4,Material.NETHER_STAR,d.fullName(),null,
   "Race: "+CharacterCreation.card(d.race).label(),"Base power: "+(long)d.power(),
   "Active: "+Kaioken.label(d),"Power release: "+d.release+"%",plugin.lives().label(p));
  button(h,7,Material.GLOWSTONE_DUST,"Energy reserves",null,
   "Ki: "+d.kiLabel(),"Stamina: "+(int)d.stamina+"/"+(int)d.maxStamina(),
   "Health: "+Math.round(p.getHealth())+"/"+Math.round(p.getMaxHealth()));
  go(h,10,Material.PLAYER_HEAD,"Character","character","Race, boon and flaw");icon(h,10,"menu_character");
  cmd(h,11,Material.IRON_SWORD,"Attributes","stats",d.points+" points available");icon(h,11,"menu_attributes");
  go(h,12,Material.BLAZE_POWDER,"Transformations","forms","Racial paths and Kaioken");icon(h,12,"menu_forms");
  cmd(h,13,Material.FIRE_CHARGE,"Techniques","techniques",DashboardView.knownTechniques(d)+"/"+TechniqueProgression.ALL.size()+" unlocked");
  icon(h,13,"kamehameha");
  go(h,14,Material.ENCHANTED_BOOK,"Mastery","mastery","Forms and technique training");icon(h,14,"menu_mastery");
  go(h,15,Material.REDSTONE,"Power & combat","power","Flight, Ki and power release");icon(h,15,"menu_power");
  go(h,16,Material.EXPERIENCE_BOTTLE,"Progression","progression","Suggested next steps");icon(h,16,"menu_progression");
  go(h,19,Material.BOOK,"Training","training",d.trainingKills+"/5 hostile mobs","Training points: "+d.trainingPoints);icon(h,19,"training_weights");
  go(h,20,Material.WRITABLE_BOOK,"Story campaign","story",DashboardView.campaignLabel(d));icon(h,20,"menu_campaign");
  go(h,21,Material.GOLD_NUGGET,"Dragon Balls","wishes","Collected stars: "+collectedStars(p).size()+"/7");icon(h,21,"dragon_ball_4");
  go(h,22,Material.GOLD_NUGGET,"Fusion","fusion","Dance and Potara");icon(h,22,"potara");
  go(h,23,Material.COMPASS,"Planets","planets","Visit configured destinations");icon(h,23,"dragon_radar");icon(h,23,"menu_planets");
  go(h,24,Material.GOLDEN_SWORD,"Tournaments","tournament","Duel and arena registration");icon(h,24,"menu_tournament");
  cmd(h,25,Material.CHEST,"Equipment recipes","equipment","Craft useful gear and consumables");icon(h,25,"battle_armor");
  go(h,38,Material.NETHER_STAR,"Racial advancement","racial","Rank "+RaceProgression.rank(d)+"/3","Spend earned training points.");
  var objective=DashboardView.next(d);
  go(h,29,Material.COMPASS,"Next objective","progression",objective.title(),objective.detail());
  cmd(h,31,Material.WRITTEN_BOOK,"Warrior guide","tutorial","22 tutorial pages; available without the pack");icon(h,31,"menu_guide");
  button(h,33,Material.PAPER,"Visual status",null,h.menuArt?"Beta 13 menu art available":h.packed?"Existing pack models active":"Vanilla icons active","Install the matching pack for models and HUD art.");
  if(p.hasPermission("dragonuniverse.admin")){go(h,40,Material.COMMAND_BLOCK,"Administration","admin");icon(h,40,"menu_admin");}
  button(h,49,Material.BARRIER,"Close",Player::closeInventory);
 }
 private Set<Integer> collectedStars(Player p){
  Set<Integer> stars=new TreeSet<>();
  for(var item:p.getInventory().getStorageContents()){
   Integer n=plugin.ballNumber(item);if(n!=null&&n>=1&&n<=7)stars.add(n);
  }
  return stars;
 }
 private void racialPage(Holder h,Player p,Profile d){
  frame(h);
  if(d.race==null||!CharacterCreation.complete(d)||d.characterName.isBlank()){
   go(h,22,Material.PLAYER_HEAD,"Create your character first","character");back(h,"main");return;
  }
  var race=d.race;
  int rank=RaceProgression.rank(d);
  button(h,4,raceIcon(race),CharacterCreation.card(race).label()+" advancement",null,
    "Rank "+rank+"/3","Available training points: "+d.trainingPoints,"New rank bonuses are suspended while fused.");
  int[] slots={20,22,24};
  for(var tier:RaceProgression.tiers(race)){
   boolean owned=rank>=tier.rank(),ready=RaceProgression.eligible(d,tier);
   var lore=new ArrayList<String>();
   lore.add(owned?"UNLOCKED":ready?"AVAILABLE":"LOCKED");
   lore.add(tier.benefit());
   lore.add("Level "+d.level()+"/"+tier.level());
   lore.add("Training points: "+d.trainingPoints+"/"+tier.cost());
   lore.add(RaceProgression.trialLabel(tier)+": "+RaceProgression.progress(d,tier)+"/"+tier.target());
   if(ready)lore.add("Click to purchase this permanent rank.");
   button(h,slots[tier.rank()-1],owned?Material.LIME_DYE:ready?Material.GOLD_INGOT:Material.GRAY_DYE,
    tier.name(),ready?q->{
     if(q.getGameMode()!=GameMode.SURVIVAL||q.isDead()||plugin.fusions().active(q)||plugin.adventures().inDuel(q)){q.sendMessage("Racial advancement requires unfused Survival outside a duel.");return;}
     if(RaceProgression.purchase(plugin.profile(q),tier.rank(),race)){plugin.refresh(q);q.sendMessage("§aRacial rank unlocked: "+tier.name());}
     else q.sendMessage("Rank requirements have changed.");
     open(q,"racial");
    }:null,lore.toArray(String[]::new));
  }
  var skill=RacialSkills.skill(race);
  long remaining=RacialSkills.remaining(d,System.currentTimeMillis());
  boolean skillReady=rank>=2&&remaining==0;
  button(h,31,skillReady?Material.FIRE_CHARGE:Material.GRAY_DYE,skill.name(),skillReady?q->{q.closeInventory();plugin.useRacialSkill(q);}:null,
   skill.description(),"Requires rank 2, base form, no Kaioken.","Cost: "+skill.stamina()+" stamina, "+skill.ki()+" Ki",
   rank<2?"Locked":remaining>0?"Cooldown: "+remaining+"s":"Click to activate",
   "Cooldown after use: "+skill.cooldown()+" seconds");
  go(h,30,Material.BOOK,"Training","training","Earn training points and complete racial trials.");
  go(h,32,Material.BLAZE_POWDER,"Transformations","forms","Racial ranks do not replace form mastery.");
  if(RacialLegacies.supported(race))go(h,40,Material.NETHER_STAR,race==Profile.Race.NAMEKIAN?"Assimilation":"Absorption","racial_legacy","Completed: "+RacialLegacies.count(d)+"/3");
  go(h,46,Material.EXPERIENCE_BOTTLE,"Progression","progression");
  back(h,"main");
 }
 private void racialLegacyPage(Holder h,Player p,Profile d){
  frame(h);var race=d.race;
  if(!RacialLegacies.supported(race)){button(h,22,Material.GRAY_DYE,"Not available for your race",null);back(h,"racial");return;}
  boolean namekian=race==Profile.Race.NAMEKIAN,near=!namekian||plugin.adventures().nearMaster(p);
  button(h,4,Material.NETHER_STAR,namekian?"Namekian assimilation":"Majin absorption",null,
    "Permanent legacy progress: "+RacialLegacies.count(d)+"/3","No player or live entity is consumed.",
    namekian?"Requires a nearby martial arts master.":"Claim echoes of defeated campaign bosses.");
  int[] slots={20,22,24};int i=0;
  for(var step:RacialLegacies.steps(race)){
   int n=++i;boolean owned=RacialLegacies.count(d)>=n,ready=RacialLegacies.eligible(d,step)&&near;
   var lore=new ArrayList<String>();lore.add(owned?"CLAIMED":ready?"AVAILABLE":"LOCKED");
   lore.add(step.benefit());lore.add("Level "+d.level()+"/"+step.level());lore.add("Racial rank "+RaceProgression.rank(d)+"/"+step.rank());lore.add("TP "+d.trainingPoints+"/"+step.cost());
   if(namekian){lore.add("Meditation sessions: "+d.specialTraining.getOrDefault("meditation",0)+"/"+step.meditation());lore.add(near?"Mentor nearby":"Visit a martial arts master");}
   else lore.add("Defeat "+RacialLegacies.bossRequirement(step)+" in your campaign.");
   lore.add("Base form without Kaioken; bonuses pause during fusion.");
   button(h,slots[n-1],owned?Material.LIME_DYE:ready?Material.GOLD_INGOT:Material.GRAY_DYE,step.name(),
    ready?q->{plugin.claimRacialLegacy(q,race,n);open(q,"racial_legacy");}:null,lore.toArray(String[]::new));
  }
  go(h,31,Material.BOOK,namekian?"Training":"Story campaign",namekian?"training":"story");back(h,"racial");
 }
 private void progressionPage(Holder h,Profile d){
  frame(h);
  var objective=DashboardView.next(d);
  button(h,4,Material.NETHER_STAR,"Your next objective",null,objective.title(),objective.detail(),"Level "+d.level(),"XP: "+ProgressionView.bar(Stats.xpIntoLevel(d.xp),Stats.xpForNext(d.xp)));
  go(h,10,Material.PLAYER_HEAD,"Character","character","Race and identity");
  cmd(h,11,Material.IRON_SWORD,"Spend attribute points","stats","Available: "+d.points);
  go(h,12,Material.BLAZE_POWDER,"Transformation tree","forms","Current form: "+ProgressionView.label(d.form));
  go(h,13,Material.ENCHANTED_BOOK,"Form mastery","mastery","Base: "+ProgressionView.bar(d.mastery.getOrDefault("base",0),100));
  cmd(h,14,Material.FIRE_CHARGE,"Learn techniques","techniques",DashboardView.knownTechniques(d)+"/"+TechniqueProgression.ALL.size()+" unlocked");icon(h,14,"kiblast");
  go(h,15,Material.BOOK,"Technique mastery","technique_mastery","Train attacks against hostile mobs");
  go(h,19,Material.NETHER_STAR,"Racial advancement","racial","Rank "+RaceProgression.rank(d)+"/3");
  go(h,21,Material.IRON_BLOCK,"Training","training","Combat challenge: "+d.trainingKills+"/5","Training points: "+d.trainingPoints);icon(h,21,"training_weights");
  go(h,23,Material.WRITABLE_BOOK,"Story campaign","story",DashboardView.campaignLabel(d),"Chapters complete: "+Math.max(0,Math.min(RpgRules.STAGES.size(),d.campaignStage))+"/"+RpgRules.STAGES.size());
  cmd(h,31,Material.WRITTEN_BOOK,"Warrior guide","tutorial","Learn the rules at your own pace");
  back(h,"main");
 }
 private void storyPage(Holder h,Profile d){
  frame(h);
  var current=RpgRules.stage(d);
  button(h,4,Material.NETHER_STAR,"Story campaign",null,DashboardView.campaignLabel(d),"Chapters: "+Math.max(0,Math.min(RpgRules.STAGES.size(),d.campaignStage))+"/"+RpgRules.STAGES.size());
  int[] slots={10,12,14,16,28,30,32,34};
  for(int i=0;i<RpgRules.STAGES.size();i++){
   var stage=RpgRules.STAGES.get(i);
   boolean active=i==d.campaignStage,done=i<d.campaignStage;
   var lore=new ArrayList<String>();lore.add(stage.saga());lore.add(done?"COMPLETED":active?"CURRENT CHAPTER":"LOCKED");
   lore.add("Requires level "+stage.level()+" and "+stage.kills()+" hostile mobs");
   if(active){lore.add("Your level: "+d.level()+"/"+stage.level());lore.add("Enemy progress: "+ProgressionView.bar(d.campaignKills,stage.kills()));}
   lore.add("Reward: "+stage.xp()+" base XP, "+stage.tp()+" training points");
   button(h,slots[i],done?Material.LIME_DYE:active?Material.ZOMBIE_HEAD:Material.GRAY_DYE,stage.boss(),null,lore.toArray(String[]::new));
   if(active)icon(h,slots[i],"boss_"+stage.id());
  }
  if(current!=null&&RpgRules.ready(d))cmd(h,22,Material.IRON_SWORD,"Fight "+current.boss(),"campaign fight","Start your personal encounter");
  else button(h,22,Material.GRAY_DYE,current==null?"Campaign complete":"Complete your objectives first",null);
  cmd(h,40,Material.BARRIER,"Abandon active encounter","campaign abandon","Chapter progress is retained");
  go(h,46,Material.EXPERIENCE_BOTTLE,"Progression","progression");back(h,"main");
 }
 private void wishesPage(Holder h,Player p){
  frame(h);
  var stars=collectedStars(p);
  button(h,4,Material.NETHER_STAR,"Dragon Balls",null,"Collected stars: "+stars.size()+"/7","Collect each unique star before making a wish.","Dragon Balls can be dropped and are not death-protected.");
  for(int n=1;n<=7;n++){
   int slot=9+n;
   button(h,slot,stars.contains(n)?Material.GOLD_NUGGET:Material.GRAY_DYE,n+"-Star Dragon Ball",null,stars.contains(n)?"Collected":"Missing");
   if(stars.contains(n))icon(h,slot,"dragon_ball_"+n);
  }
  for(String wish:List.of("potential","restore","training")){
   int slot=switch(wish){case "potential"->29;case "restore"->31;default->33;};
   String title=switch(wish){case "potential"->"Unlock potential";case "restore"->"Restore reserves";default->"Gain experience";};
   String reward=switch(wish){case "potential"->"+5 attribute points";case "restore"->"Restore health, Ki and stamina";default->"+300 base XP";};
   Material material=switch(wish){case "potential"->Material.NETHER_STAR;case "restore"->Material.GOLDEN_APPLE;default->Material.EXPERIENCE_BOTTLE;};
   if(stars.size()==7)cmd(h,slot,material,title,"dragonball wish "+wish,reward,"Consumes all seven stars");
   else button(h,slot,Material.GRAY_DYE,title,null,reward,"Requires all seven unique stars");
  }
  back(h,"main");
 }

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
  go(h,48,Material.EXPERIENCE_BOTTLE,"Progression","progression");back(h,"main");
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
 public void open(Player p,String screen){if(p.isDead()||plugin.fusions().active(p))return;boolean admin=screen.startsWith("admin");if(admin&&!p.hasPermission("dragonuniverse.admin"))return;if(!admin&&plugin.lives().eliminated(p))return;var d=plugin.profile(p);if(!admin&&screen.equals("main")&&(d.race==null||d.characterName.isBlank())){open(p,"character");return;}String title=screen.equals("character")?(CharacterCreation.complete(d)?"Warrior profile":"Character creation"):screen.startsWith("race_confirm_")?"Confirm race":screen.replace('_',' ');
 var h=page(p,title,admin);
 if(screen.startsWith("race_confirm_")){
  try{var race=Profile.Race.valueOf(screen.substring("race_confirm_".length()).toUpperCase(Locale.ROOT));confirmRacePage(h,p,d,race);p.openInventory(h.inventory);}catch(IllegalArgumentException ex){open(p,"character");}return;
 }
 switch(screen){
 case "main" -> mainPage(h,p,d);
 case "character" -> characterPage(h,p,d);
 case "progression" -> progressionPage(h,d);
 case "racial" -> racialPage(h,p,d);
 case "racial_legacy" -> racialLegacyPage(h,p,d);
 case "forms" -> formPage(h,p,d);
 case "confirm_super_saiyan_4","confirm_super_saiyan_god" -> confirmPath(h,d,screen.substring(8));
 case "kaioken" -> kaiokenPage(h,d);
 case "training" -> trainingPage(h,p,d);
 case "story" -> storyPage(h,d);
 case "wishes" -> wishesPage(h,p);
 case "fusion" -> {go(h,20,Material.FEATHER,"Dance partner","dance");go(h,22,Material.GOLD_NUGGET,"Potara partner","potara");go(h,24,Material.LIME_DYE,"Accept invitation","accept");back(h,"main");}
 case "dance","potara","accept" -> {int k=9;for(Player q:Bukkit.getOnlinePlayers()){if(k>=45)break;if(q==p||q.getWorld()!=p.getWorld()||q.getLocation().distanceSquared(p.getLocation())>9)continue;cmd(h,k++,Material.PLAYER_HEAD,q.getName(),screen.equals("accept")?"fusion accept "+q.getName():"fusion invite "+q.getName()+" "+screen);}back(h,"fusion");}
 case "planets" -> {var section=plugin.getConfig().getConfigurationSection("adventure.planets");int k=9;if(section!=null)for(String id:section.getKeys(false)){if(k>=45)break;cmd(h,k++,Material.ENDER_PEARL,id,"planet "+id);}back(h,"main");}
 case "tournament" -> {cmd(h,20,Material.GOLDEN_SWORD,"Join tournament","tournament join");cmd(h,22,Material.BOOK,"Status","tournament status");cmd(h,24,Material.BARRIER,"Leave","tournament leave");back(h,"main");}
 case "power" -> {int k=9;for(int n=10;n<=100;n+=10)cmd(h,k++,Material.REDSTONE,"Release "+n+"%","power "+n);cmd(h,23,Material.FEATHER,"Toggle flight","kifly");cmd(h,24,Material.BLAZE_POWDER,d.infiniteKi()?"Infinite Ki":"Charge Ki","ki charge");cmd(h,25,Material.IRON_SWORD,"Aerial launch","aerial launch","Arm your next hit; 15 stamina.");cmd(h,29,Material.FEATHER,"Pursue target","aerial pursue","Close in on your recent opponent; 12 stamina.");cmd(h,31,Material.FIRE_CHARGE,"Flight burst","aerial burst","15 Ki; requires active Ki flight.");cmd(h,33,Material.ANVIL,"Ground slam","aerial slam","Arm for 5 seconds; 20 stamina on airborne hit.","Both fighters must be airborne; 6s cooldown.");back(h,"main");}
 case "mastery","technique_mastery" -> masteryPage(h,d,screen.equals("technique_mastery"));
 case "admin" -> adminHome(h,p);
 case "admin_masters" -> adminMasters(h);
 case "admin_gravity" -> adminGravity(h);
 case "admin_lives" -> adminLives(h);
 case "admin_lives_confirm" -> adminLifeConfirm(h);
 case "admin_terrain" -> adminTerrain(h,p);
 case "admin_terrain_abilities" -> adminTerrainAbilities(h);
 case "admin_performance" -> {int k=20;for(String quality:List.of("low","balanced","high"))button(h,k++,Material.REDSTONE,quality,q->{var c=plugin.getConfig();int interval=quality.equals("low")?20:quality.equals("high")?4:8;c.set("visual.aura-interval",interval);c.set("visual.aura-particles",quality.equals("low")?2:quality.equals("high")?6:4);c.set("combat.trail-interval",quality.equals("low")?3:quality.equals("high")?1:2);c.set("combat.max-shots",quality.equals("low")?16:quality.equals("high")?48:24);plugin.saveConfig();plugin.getLogger().info("Admin "+q.getName()+": performance preset "+quality);open(q,"admin_performance");});back(h,"admin");}
 case "admin_players" -> adminPlayers(h,0);
 default -> {if(screen.startsWith("admin_players_")){try{adminPlayers(h,Integer.parseInt(screen.substring("admin_players_".length())));}catch(NumberFormatException ex){return;}}else if(screen.startsWith("admin_target_")){String name=screen.substring("admin_target_".length());if(Bukkit.getPlayerExact(name)==null)return;cmd(h,10,Material.BOOK,"Inspect","duadmin inspect "+name);cmd(h,11,Material.GOLDEN_APPLE,"Restore","duadmin restore "+name);cmd(h,12,Material.EXPERIENCE_BOTTLE,"Give 100 XP","duadmin xp "+name+" 100");cmd(h,13,Material.NETHER_STAR,"Give 10 points","duadmin points "+name+" 10");int k=0;int[] slots={14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,41,42,43};for(String f:new TreeSet<>(Forms.ALL.keySet()))cmd(h,slots[k++],Material.BLAZE_POWDER,"Force "+ProgressionView.label(f),"duadmin transform "+name+" "+f);cmd(h,40,Material.MILK_BUCKET,"Force base","duadmin transform "+name+" base");button(h,46,Material.PAPER,"Void unfair death",null,"/duadmin pd void "+name+" <reason>","Replaces current character with latest archived death.");back(h,"admin_players");}else return;}
 }
 p.openInventory(h.inventory);
 }
 @EventHandler public void click(InventoryClickEvent e){if(!(e.getView().getTopInventory().getHolder() instanceof Holder h))return;e.setCancelled(true);if(!(e.getWhoClicked() instanceof Player p)||!h.owner.equals(p.getUniqueId())||!e.isLeftClick()||p.isDead()||plugin.fusions().active(p)||h.admin&&!p.hasPermission("dragonuniverse.admin"))return;var action=h.actions.get(e.getRawSlot());if(action!=null)Bukkit.getScheduler().runTask(plugin,()->{if(p.isOnline()&&!p.isDead()&&!plugin.fusions().active(p)&&(!h.admin||p.hasPermission("dragonuniverse.admin"))&&(h.admin||!plugin.lives().eliminated(p))&&p.getOpenInventory().getTopInventory().getHolder()==h)action.accept(p);});}
 @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Holder)e.setCancelled(true);}
}
