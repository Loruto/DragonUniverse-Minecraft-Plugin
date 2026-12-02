package com.kodari.dragonuniverse.character;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.data.ProfileStore;
import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Pending operations are durable and replayed before gameplay resumes, even after restart. */
public final class LifeSystem implements Listener {
    private final DragonUniversePlugin plugin;
    private final ProfileStore store;
    private final Path folder;
    private final PdArchive archives;
    private final Set<UUID> pending=new HashSet<>(), finishing=new HashSet<>();
    public LifeSystem(DragonUniversePlugin plugin,ProfileStore store){
        this.plugin=plugin;this.store=store;folder=plugin.getDataFolder().toPath().resolve("pending-pd");
        try{
            Files.createDirectories(folder);archives=new PdArchive(plugin.getDataFolder().toPath().resolve("pd-archives"));
            try(var paths=Files.list(folder)){paths.filter(f->f.getFileName().toString().endsWith(".yml")).forEach(f->{
                try{pending.add(UUID.fromString(f.getFileName().toString().replace(".yml","")));}catch(IllegalArgumentException ignored){}
            });}
        }catch(IOException ex){throw new IllegalStateException("Cannot initialize PD journal",ex);}
    }
    public LifeRules.Mode mode(){return plugin.getConfig().getBoolean("permanent-death.enabled",false)?LifeRules.Mode.PERMADEATH:LifeRules.Mode.OFF;}
    public boolean eliminated(Player p){return pending.contains(p.getUniqueId());}
    public String label(Player p){return eliminated(p)?"PD character data processing":mode()==LifeRules.Mode.OFF?"PD OFF... You can rest, for now...":"PD ON | One life. No second chances.";}
    public boolean allowed(Player p,String cmd){
        return !eliminated(p)||Set.of("pd","lives").contains(cmd)||cmd.equals("duadmin")&&p.hasPermission("dragonuniverse.admin");
    }
    private Path file(UUID id){return folder.resolve(id+".yml");}
    private static List<ItemStack> copy(ItemStack[] items){var list=new ArrayList<ItemStack>();for(var item:items)list.add(item==null?null:item.clone());return list;}
    private static ItemStack[] items(YamlConfiguration y,String key,int size)throws IOException{
        var list=y.getList(key);if(list==null||list.size()!=size)throw new IOException("Invalid "+key+" snapshot");
        ItemStack[] result=new ItemStack[size];
        for(int i=0;i<size;i++){Object item=list.get(i);if(item!=null&&!(item instanceof ItemStack))throw new IOException("Invalid item");result[i]=item==null?null:((ItemStack)item).clone();}
        return result;
    }
    private static void write(Path path,YamlConfiguration y)throws IOException{
        Files.createDirectories(path.getParent());Path temp=path.resolveSibling(path.getFileName()+".tmp");y.save(temp.toFile());
        try(var channel=java.nio.channels.FileChannel.open(temp,StandardOpenOption.WRITE)){channel.force(true);}
        PdArchive.move(temp,path,true);
    }
    private static YamlConfiguration read(Path path)throws IOException{
        var y=new YamlConfiguration();
        try{y.load(path.toFile());}catch(org.bukkit.configuration.InvalidConfigurationException ex){throw new IOException(ex);}
        return y;
    }
    private String archive(UUID id,YamlConfiguration y)throws IOException{
        String key=y.getString("archive-id");if(!PdArchive.valid(key)){key=PdArchive.id(y.getLong("time",System.currentTimeMillis()));y.set("archive-id",key);write(file(id),y);}
        Path dest=archives.path(id,key,false);
        if(!Files.exists(dest)&&!Files.exists(archives.path(id,key,true)))write(dest,y);
        return key;
    }
    private void clearInventory(Player p){
        p.closeInventory();p.getInventory().clear();p.getEnderChest().clear();p.setItemOnCursor(null);
        p.setTotalExperience(0);p.setLevel(0);p.setExp(0);p.setFoodLevel(20);p.setSaturation(5);p.setExhaustion(0);
        p.setFireTicks(0);p.setFallDistance(0);p.setAbsorptionAmount(0);
        for(var effect:p.getActivePotionEffects())p.removePotionEffect(effect.getType());
    }
    private void reset(Player p)throws IOException{
        if(plugin.fusions().active(p))plugin.fusions().end(p,"PD character rollback");
        plugin.resetCharacterSession(p);clearInventory(p);
        store.replace(p.getUniqueId(),new Profile());plugin.applyAttributes(p);
        if(!p.isDead())p.setHealth(p.getMaxHealth());
        p.saveData();
    }
    private void snapshot(Player p,String cause)throws IOException{
        UUID id=p.getUniqueId();
        var y=new YamlConfiguration();y.set("profile",store.snapshot(id));y.set("inventory",copy(p.getInventory().getContents()));
        y.set("ender",copy(p.getEnderChest().getContents()));y.set("cursor",p.getItemOnCursor());
        long now=System.currentTimeMillis();y.set("archive-id",PdArchive.id(now));y.set("time",now);y.set("player-name",p.getName());y.set("character-name",plugin.profile(p).fullName());y.set("operation","wipe");y.set("cause",cause);
        y.set("level",p.getLevel());y.set("exp",p.getExp());y.set("total-exp",p.getTotalExperience());
        write(file(id),y);pending.add(id);
    }
    // Before the main plugin's NORMAL quit handler unloads the profile.
    // Fusion LOWEST quit cleanup has already restored personal reserves.
    @EventHandler(priority=EventPriority.LOW)
    public void disconnect(PlayerQuitEvent e){
        Player p=e.getPlayer();
        if(!LifeRules.shouldWipeDisconnect(plugin.profile(p),mode()==LifeRules.Mode.PERMADEATH,p.getGameMode()==GameMode.SURVIVAL,eliminated(p),Bukkit.isStopping()))return;
        try{
            snapshot(p,"DISCONNECT:"+e.getReason().name());
            plugin.getLogger().info("PD disconnect wipe recorded: "+p.getUniqueId()+" | "+p.getName()+" | "+e.getReason());
            e.quitMessage(net.kyori.adventure.text.Component.text(plugin.profile(p).fullName()+" ("+p.getName()+") has fallen. Cause: departure during PD.",net.kyori.adventure.text.format.NamedTextColor.RED));
        }catch(IOException|RuntimeException ex){plugin.getLogger().severe("PD disconnect snapshot failed for "+p.getUniqueId()+": "+ex.getMessage());}
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void death(PlayerDeathEvent e){
        Player p=e.getEntity();UUID id=p.getUniqueId();
        if(!LifeRules.shouldWipe(plugin.profile(p),mode()==LifeRules.Mode.PERMADEATH,p.getGameMode()==GameMode.SURVIVAL,eliminated(p)))return;
        try{
            snapshot(p,"DEATH");
            e.setKeepInventory(false);e.getDrops().clear();e.getItemsToKeep().clear();e.setDroppedExp(0);
            e.setKeepLevel(false);e.setNewExp(0);e.setNewLevel(0);e.setNewTotalExp(0);
            p.sendMessage("§4Your story has ended. §7Your character will be wiped on respawn. Staff may void unfair deaths.");
        }catch(IOException|RuntimeException ex){
            plugin.getLogger().severe("PD snapshot failed for "+id+": "+ex.getMessage());
            p.sendMessage("§cPD snapshot failed; staff must review this death.");
        }
    }
    private void survival(Player p){
        UUID id=p.getUniqueId();finishing.add(id);
        try{p.setGameMode(GameMode.SURVIVAL);}finally{finishing.remove(id);}
        if(p.getGameMode()!=GameMode.SURVIVAL)throw new IllegalStateException("Survival transition rejected");
    }
    public void reconcile(Player p){
        UUID id=p.getUniqueId();if(!pending.contains(id)||!p.isOnline()||p.isDead())return;
        try{
            var y=read(file(id));
            if(y.getString("operation","wipe").equals("void")){
                restore(p,y);survival(p);p.saveData();
                archives.consume(id,y.getString("archive-id"));
                Files.delete(file(id));pending.remove(id);
                p.sendMessage("§7Fate has been rewritten. §fStaff voided your death and restored your original character, replacing your current one.");
            }else{
                archive(id,y);reset(p);survival(p);p.teleport(p.getWorld().getSpawnLocation());p.saveData();
                Files.delete(file(id));pending.remove(id);
                plugin.giveGuide(p);
                p.sendMessage("§8Your former life is gone. §7Begin a new story with /createcharacter. Staff may still void your previous death.");
            }
        }catch(IOException|RuntimeException ex){
            if(pending.contains(id)&&p.getGameMode()!=GameMode.SPECTATOR)p.setGameMode(GameMode.SPECTATOR);
            plugin.getLogger().severe("PD operation failed for "+id+": "+ex.getMessage());
        }
    }
    public void reconcileAll(){for(Player p:Bukkit.getOnlinePlayers())reconcile(p);}
    private void restore(Player p,YamlConfiguration y)throws IOException{
        UUID id=p.getUniqueId();String snapshot=y.getString("profile");
        if(snapshot==null||snapshot.isBlank())throw new IOException("Missing profile snapshot");
        var check=new YamlConfiguration();
        try{check.loadFromString(snapshot);}catch(org.bukkit.configuration.InvalidConfigurationException ex){throw new IOException(ex);}
        if(check.getString("race","").isBlank()||check.getString("character-name","").isBlank())throw new IOException("Incomplete profile");
        ItemStack[] inventory=items(y,"inventory",p.getInventory().getSize()),ender=items(y,"ender",p.getEnderChest().getSize());
        reset(p);store.restore(id,snapshot);plugin.applyAttributes(p);
        p.getInventory().setContents(inventory);p.getEnderChest().setContents(ender);p.setItemOnCursor(y.getItemStack("cursor"));
        p.setLevel(Math.max(0,y.getInt("level")));p.setExp((float)Math.max(0,Math.min(1,y.getDouble("exp"))));p.setTotalExperience(Math.max(0,y.getInt("total-exp")));
        p.setHealth(p.getMaxHealth());
    }
    public UUID resolve(String name){
        try{return UUID.fromString(name);}catch(IllegalArgumentException ignored){}
        Player online=Bukkit.getPlayerExact(name);if(online!=null)return online.getUniqueId();
        UUID match=null;
        for(OfflinePlayer p:Bukkit.getOfflinePlayers())if(p.getName()!=null&&p.getName().equalsIgnoreCase(name)){
            if(match!=null&&!match.equals(p.getUniqueId()))return null;match=p.getUniqueId();
        }
        return match;
    }
    public String history(UUID id){
        try{
            if(pending.contains(id)){var y=read(file(id));return "Pending "+y.getString("operation","wipe")+" | "+y.getString("character-name","Previous character")+" | "+y.getString("cause","DEATH")+" | "+new Date(y.getLong("time"));}
            var latest=archives.latest(id);if(latest.isEmpty())return "No archived PD death.";
            var r=latest.get();var y=read(r.path());return r.id()+" | "+y.getString("character-name","Previous character")+" | "+y.getString("cause","DEATH")+" | "+new Date(y.getLong("time"))+" | "+(r.consumed()?"VOIDED":"VOIDABLE");
        }catch(IOException ex){return "Cannot read PD archive: "+ex.getMessage();}
    }
    public enum VoidResult { NONE, QUEUED, APPLIED }
    public VoidResult voidDeath(UUID id,String actor,String reason){
        if(reason.isBlank())return VoidResult.NONE;
        try{
            YamlConfiguration y;
            if(pending.contains(id)){
                y=read(file(id));if(y.getString("operation","wipe").equals("void"))return VoidResult.NONE;
                archive(id,y);
            }else{
                var latest=archives.latest(id);if(latest.isEmpty()||latest.get().consumed())return VoidResult.NONE;
                y=read(latest.get().path());y.set("archive-id",latest.get().id());
            }
            if(y.getString("profile","").isBlank()||!PdArchive.valid(y.getString("archive-id")))throw new IOException("Invalid death archive");
            y.set("operation","void");y.set("void-actor",actor);y.set("void-reason",reason);
            write(file(id),y);pending.add(id);
            plugin.getLogger().info("PD void queued: "+id+" | "+y.getString("archive-id")+" | "+actor+" | "+reason);
            Player p=Bukkit.getPlayer(id);
            if(p!=null&&p.isOnline()&&!p.isDead())reconcile(p);
            return pending.contains(id)?VoidResult.QUEUED:VoidResult.APPLIED;
        }catch(IOException|RuntimeException ex){plugin.getLogger().severe("PD void failed for "+id+": "+ex.getMessage());return VoidResult.NONE;}
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void modeChange(PlayerGameModeChangeEvent e){if(eliminated(e.getPlayer())&&!finishing.contains(e.getPlayer().getUniqueId())&&e.getNewGameMode()!=GameMode.SPECTATOR)e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void command(PlayerCommandPreprocessEvent e){
        Player p=e.getPlayer();if(!eliminated(p))return;
        String label=e.getMessage().substring(1).split("\\s+",2)[0].toLowerCase(Locale.ROOT);
        if(label.startsWith("dragonuniverse:"))label=label.substring("dragonuniverse:".length());
        if(label.equals("dragonuniverse"))label="du";else if(label.equals("duguide"))label="tutorial";else if(label.equals("dragonadmin"))label="duadmin";
        var cmd=plugin.getCommand(label);if(cmd==null||allowed(p,cmd.getName()))return;
        e.setCancelled(true);p.sendMessage("§cCharacter data is being processed.");
    }
}
