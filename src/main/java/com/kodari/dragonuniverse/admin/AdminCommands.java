package com.kodari.dragonuniverse.admin;
import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.form.Forms;
import com.kodari.dragonuniverse.combat.TechniqueProgression;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import java.util.*;

/** Explicit operator overrides. Normal player commands never inherit these bypasses. */
public final class AdminCommands implements TabExecutor {
 private final DragonUniversePlugin plugin;
 private static final List<String> OPS=List.of("inspect","lives","race","racialrank","racialready","raciallegacy","stat","points","xp","mastery","techmastery","unlockform","revokeform","transform","unlocktech","revoketech","restore","giveball","terrain","ability","kaioken","givepotara","givescouter","endfusion","setplanet","setarena","spawnboss","setgravity","spawnmaster");
 public AdminCommands(DragonUniversePlugin plugin){this.plugin=plugin;}
 private static String lower(String s){return s.toLowerCase(Locale.ROOT);}
 private static int number(String s,int min,int max){int n=Integer.parseInt(s);if(n<min||n>max)throw new IllegalArgumentException("Expected "+min+"–"+max);return n;}
 private static void require(boolean valid,String message){if(!valid)throw new IllegalArgumentException(message);}
 private static boolean toggle(String s){require(s.equalsIgnoreCase("on")||s.equalsIgnoreCase("off"),"Use on or off");return s.equalsIgnoreCase("on");}
 private void help(CommandSender s){s.sendMessage("/duadmin <inspect|race|stat|points|xp|mastery|techmastery|unlockform|revokeform|transform|unlocktech|revoketech|restore|giveball> <online-player> [value] [amount]");s.sendMessage("/duadmin terrain status | global <on/off> | world <world> <on/off> | ability <id> <on/off>");s.sendMessage("/duadmin ability <id> <damage|range|cooldown> <value> | /duadmin terrain <radius|limit|budget> <value>");s.sendMessage("/duadmin kaioken <player> <1|2|3|10|20|off> | /duadmin mastery <player> instinct <0-100>");s.sendMessage("/duadmin givepotara <player> | givescouter <player> | endfusion <player>");s.sendMessage("In-game: /duadmin spawnmaster | spawnboss | setgravity | setplanet <id> | setarena <a|b>");s.sendMessage("/duadmin racialrank <player> <0-3> (set current race rank) | /duadmin racialready <player> (reset racial skill cooldown)");s.sendMessage("/duadmin raciallegacy <player> <0-3> (Namekian or Majin)");s.sendMessage("/duadmin lives status | mode <off|lives|permadeath> | maximum <1-100> | duels <on|off> (exempt) | set <online-player> <remaining> | revive <online-player>");s.sendMessage("points/xp add amounts; stat/mastery/techmastery set values. unlockform/tech are permanent grants; transform is temporary.");}
 @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] a){
  if(!sender.hasPermission("dragonuniverse.admin")){sender.sendMessage("No permission.");return true;}
  if(a.length==0&&sender instanceof Player p){plugin.openMenu(p,true);return true;}
  if(a.length==0||a[0].equalsIgnoreCase("help")){help(sender);return true;}
  try{
   String op=lower(a[0]);
   if(op.equals("lives")){lives(sender,a);return true;}
   if(op.equals("terrain")){terrain(sender,a);return true;}
   if(op.equals("ability")){require(a.length==4&&TechniqueProgression.ALL.containsKey(lower(a[1])),"ability <id> <damage|range|cooldown> <value>");String field=lower(a[2]);int max=switch(field){case "damage"->100;case "range"->64;case "cooldown"->300;default->throw new IllegalArgumentException("Unknown ability setting");};plugin.getConfig().set("abilities."+lower(a[1])+"."+field,number(a[3],1,max));plugin.saveConfig();audit(sender,a);sender.sendMessage("Ability setting saved for future casts.");return true;}
   if(Set.of("setplanet","setarena","spawnboss","setgravity","spawnmaster").contains(op)){require(sender instanceof Player,"In-game only");plugin.adventures().admin((Player)sender,a);audit(sender,a);return true;}
   require(OPS.contains(op)&&a.length>=2,"Unknown command or missing player. /duadmin help");Player target=Bukkit.getPlayerExact(a[1]);require(target!=null,"Player must be online.");Profile p=plugin.profile(target);String v=a.length>2?lower(a[2]):"";
   if(op.equals("endfusion")){plugin.fusions().end(target,"admin ended fusion");audit(sender,a);return true;}
   require(!plugin.fusions().active(target)||op.equals("inspect"),"End target fusion first.");
   require(op.equals("race")||op.equals("inspect")||p.race!=null,"Set target race first.");
   switch(op){
    case "inspect" -> {sender.sendMessage(target.getName()+" | "+p.race+" | Level "+p.level()+" | XP "+p.xp+" | Points "+p.points+" | Saiyan path "+p.saiyanPath+" | Form "+com.kodari.dragonuniverse.form.Kaioken.label(p)+" | Power "+p.power());sender.sendMessage("Ki: "+p.kiLabel()+" | Stamina: "+(int)p.stamina+"/"+(int)p.maxStamina()+" | Hosted pack: "+plugin.packStatusDescription(target));sender.sendMessage(plugin.transformationDiagnostics(target));sender.sendMessage("Stats "+p.stats+" | Form mastery "+p.mastery+" | Technique mastery "+p.techniqueMastery);sender.sendMessage("Racial advancement: "+RaceProgression.rank(p)+"/3 | "+p.racialRanks+" | Skill cooldown: "+RacialSkills.remaining(p,System.currentTimeMillis())+"s");sender.sendMessage(plugin.lives().label(target));sender.sendMessage("Namekian legacies: "+p.namekianLegacies+" | Majin essences: "+p.majinEssences);sender.sendMessage("Granted forms: "+p.grantedForms+" | Granted techniques: "+p.grantedTechniques);return true;}
    case "race" -> {require(a.length==3,"race <player> <race>");var race=Profile.Race.valueOf(v.toUpperCase(Locale.ROOT));plugin.base(target);p.race=race;}
    case "raciallegacy" -> {require(a.length==3&&RacialLegacies.setCount(p,number(v,0,3)),"raciallegacy <player> <0-3> (Namekian or Majin)");}
    case "racialrank" -> {require(a.length==3&&RaceProgression.setRank(p,number(v,0,3)),"racialrank <player> <0-3>");RacialSkills.cancel(p);}
    case "racialready" -> {require(a.length==2,"racialready <player>");p.racialSkillReadyAt=0;RacialSkills.cancel(p);}
    case "stat" -> {require(a.length==4,"stat <player> <attribute> <1-100>");p.stats.put(Profile.Stat.valueOf(v.toUpperCase(Locale.ROOT)),number(a[3],1,100));}
    case "points" -> {require(a.length==3,"points <player> <amount>");p.grantPoints(number(v,0,1000000));}
    case "xp" -> {require(a.length==3,"xp <player> <amount>");p.reward(number(v,0,100000000));}
    case "mastery" -> {require(a.length==4,"mastery <player> <form/base> <0-100>");String f=Forms.normalize(v);require(f.equals("base")||f.equals("instinct")||Forms.ALL.containsKey(f),"Unknown form");p.mastery.put(f,number(a[3],0,100));}
    case "techmastery" -> {require(a.length==4&&TechniqueProgression.ALL.containsKey(v),"techmastery <player> <technique> <0-100>");p.techniqueMastery.put(v,number(a[3],0,100));}
    case "unlockform","revokeform" -> {String f=Forms.normalize(v);require(a.length==3&&Forms.ALL.containsKey(f),"Unknown form");if(op.equals("unlockform"))require(Forms.grant(p,f),"Conflicting Saiyan path. Permanent grants cannot unlock both branches; use transform for temporary testing.");else {p.grantedForms.remove(f);if(p.form.equals(f)&&!Forms.unlock(p,f))plugin.base(target);if(f.equals("kaioken")&&!Forms.unlock(p,f))plugin.setKaioken(target,0,true);}}
    case "kaioken" -> {require(a.length==3,"kaioken <player> <1|2|3|10|20|off>");require(plugin.setKaioken(target,v.equals("off")?0:number(v,1,20),true),"Invalid tier, target unavailable or Ultra Instinct active");}
    case "transform" -> {require(a.length==3&&plugin.transform(target,Forms.normalize(v),true),"Invalid form or target unavailable");}
    case "unlocktech","revoketech" -> {require(a.length==3&&TechniqueProgression.ALL.containsKey(v),"Unknown technique");if(op.equals("unlocktech"))p.grantedTechniques.add(v);else p.grantedTechniques.remove(v);}
    case "restore" -> {require(!target.isDead(),"Target is dead");p.ki=p.maxKi();p.stamina=p.maxStamina();target.setHealth(target.getMaxHealth());}
    case "givepotara" -> {require(target.getInventory().addItem(plugin.fusions().earring()).isEmpty(),"Inventory full");}
    case "givescouter" -> {require(target.getInventory().addItem(plugin.adventures().scouter()).isEmpty(),"Inventory full");}
    case "giveball" -> {require(a.length==3,"giveball <player> <1-7>");require(target.getInventory().addItem(plugin.dragonBall(number(v,1,7))).isEmpty(),"Inventory full");}
    default -> throw new IllegalArgumentException("Unknown command");
   }
   plugin.refresh(target);sender.sendMessage("Done: "+op+" for "+target.getName());target.sendMessage("DragonUniverse admin updated your character: "+op);audit(sender,a);
  }catch(IllegalArgumentException ex){sender.sendMessage("Invalid arguments: "+ex.getMessage());}
  return true;
 }
 private void lives(CommandSender sender,String[] a){
  var system=plugin.lives();var c=plugin.getConfig();String op=a.length>1?lower(a[1]):"status";
  switch(op){
   case "status"->{sender.sendMessage("Lives mode: "+system.mode()+" | Maximum: "+system.limit()+" | Duel exemption: "+c.getBoolean("lives.exempt-duels",true));return;}
   case "mode"->{require(a.length==3&&Set.of("off","lives","permadeath").contains(lower(a[2])),"lives mode <off|lives|permadeath>");c.set("lives.mode",lower(a[2]));}
   case "maximum"->{require(a.length==3,"lives maximum <1-100>");c.set("lives.maximum",number(a[2],1,100));}
   case "duels"->{require(a.length==3,"lives duels <on|off>");c.set("lives.exempt-duels",toggle(a[2]));}
   case "set","revive"->{
    require(a.length==(op.equals("set")?4:3),"lives set <online-player> <remaining> | lives revive <online-player>");
    Player target=Bukkit.getPlayerExact(a[2]);require(target!=null,"Player must be online.");
    require(!plugin.fusions().active(target),"End target fusion first.");
    require(op.equals("set")?system.setRemaining(target,number(a[3],0,system.limit())):system.revive(target),"Requires created character; set requires enabled mode.");
    sender.sendMessage(target.getName()+" | "+system.label(target));audit(sender,a);return;
   }
   default->throw new IllegalArgumentException("Unknown lives operation");
  }
  plugin.saveConfig();system.reconcileAll();audit(sender,a);sender.sendMessage("Lives settings saved. Existing recorded deaths retained.");
 }
 private void audit(CommandSender sender,String[] a){plugin.getLogger().info("Admin "+sender.getName()+": "+String.join(" ",a));}
 private void terrain(CommandSender sender,String[] a){var c=plugin.getConfig();String op=a.length>1?lower(a[1]):"status";
  switch(op){
   case "status" -> {sender.sendMessage("Terrain: "+c.getBoolean("terrain.enabled")+" | worlds: "+(c.getBoolean("terrain.all-worlds",true)?"all except "+c.getStringList("terrain.excluded-worlds"):c.getStringList("terrain.worlds"))+" | per impact: "+c.getInt("terrain.max-per-impact",8));return;}
   case "global" -> {require(a.length==3,"terrain global <on/off>");c.set("terrain.enabled",toggle(a[2]));}
   case "world" -> {require(a.length==4&&Bukkit.getWorld(a[2])!=null,"terrain world <loaded-world> <on/off>");boolean all=c.getBoolean("terrain.all-worlds",true);String key=all?"terrain.excluded-worlds":"terrain.worlds";var worlds=new ArrayList<>(c.getStringList(key));boolean on=toggle(a[3]);if(on!=all){if(!worlds.contains(a[2]))worlds.add(a[2]);}else worlds.remove(a[2]);c.set(key,worlds);}
   case "radius","limit","budget" -> {require(a.length==3,"terrain <radius|limit|budget> <number>");String key=switch(op){case "radius"->"radius";case "limit"->"max-per-impact";default->"max-per-tick";};c.set("terrain."+key,number(a[2],0,op.equals("radius")?8:64));}
   case "ability" -> {require(a.length==4&&(TechniqueProgression.ALL.containsKey(lower(a[2]))||lower(a[2]).equals("groundslam")),"terrain ability <id> <on/off>");c.set("terrain.abilities."+lower(a[2]),toggle(a[3]));}
   default -> throw new IllegalArgumentException("Unknown terrain operation");
  }
  plugin.saveConfig();audit(sender,a);sender.sendMessage("Terrain setting saved.");
 }
 @Override public List<String> onTabComplete(CommandSender sender,Command cmd,String label,String[] a){
  if(!sender.hasPermission("dragonuniverse.admin")||a.length==0)return List.of();List<String> options=List.of();String op=lower(a[0]);
  if(a.length==1)options=OPS;else if(op.equals("lives")){if(a.length==2)options=List.of("status","mode","maximum","duels","set","revive");else if(a.length==3)options=switch(lower(a[1])){case "mode"->List.of("off","lives","permadeath");case "duels"->List.of("on","off");case "set","revive"->Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();default->List.of();};}else if(op.equals("ability")){if(a.length==2)options=new ArrayList<>(TechniqueProgression.ALL.keySet());else if(a.length==3)options=List.of("damage","range","cooldown");}else if(op.equals("terrain")){if(a.length==2)options=List.of("status","global","world","ability","radius","limit","budget");else if(a.length==3)options=switch(lower(a[1])){case "global"->List.of("on","off");case "world"->Bukkit.getWorlds().stream().map(World::getName).toList();case "ability"->{var ids=new ArrayList<>(TechniqueProgression.ALL.keySet());ids.add("groundslam");yield ids;}default->List.of();};else if(a.length==4)options=List.of("on","off");}
  else if(a.length==2)options=Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();else if(a.length==3)options=switch(op){case "race"->Arrays.stream(Profile.Race.values()).map(Enum::name).toList();case "racialrank","raciallegacy"->List.of("0","1","2","3");case "stat"->Arrays.stream(Profile.Stat.values()).map(Enum::name).toList();case "transform","mastery","unlockform","revokeform"->{var forms=new ArrayList<>(Forms.ALL.keySet());forms.add("base");if(op.equals("mastery"))forms.add("instinct");yield forms;}case "kaioken"->List.of("1","2","3","10","20","off");case "unlocktech","revoketech","techmastery"->new ArrayList<>(TechniqueProgression.ALL.keySet());default->List.of();};
  String prefix=lower(a[a.length-1]);return options.stream().filter(s->lower(s).startsWith(prefix)).sorted().toList();
 }
}
