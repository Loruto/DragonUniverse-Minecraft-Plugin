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

/** Durable pending-death journal. A void is possible only before the new character is accepted. */
public final class LifeSystem implements Listener {
    private final DragonUniversePlugin plugin;
    private final ProfileStore store;
    private final Path folder;
    private final Set<UUID> pending=new HashSet<>(), cleaned=new HashSet<>();
    public LifeSystem(DragonUniversePlugin plugin,ProfileStore store){
        this.plugin=plugin;this.store=store;folder=plugin.getDataFolder().toPath().resolve("pending-pd");
        try{
            Files.createDirectories(folder);
            try(var paths=Files.list(folder)){paths.filter(f->f.getFileName().toString().endsWith(".yml")).forEach(f->{
                try{pending.add(UUID.fromString(f.getFileName().toString().replace(".yml","")));}catch(IllegalArgumentException ignored){}
            });}
        }catch(IOException ex){throw new IllegalStateException("Cannot initialize PD journal",ex);}
    }
    public LifeRules.Mode mode(){return plugin.getConfig().getBoolean("permanent-death.enabled",false)?LifeRules.Mode.PERMADEATH:LifeRules.Mode.OFF;}
    public boolean eliminated(Player p){return pending.contains(p.getUniqueId());}
    public String label(Player p){return eliminated(p)?"PD death pending | /pd fresh":mode()==LifeRules.Mode.OFF?"PD OFF | Unlimited lives":"PD ON | 1 life";}
    public boolean allowed(Player p,String cmd){
        return !eliminated(p)||Set.of("pd","lives","createcharacter").contains(cmd)||cmd.equals("duadmin")&&p.hasPermission("dragonuniverse.admin");
    }
    private Path file(UUID id){return folder.resolve(id+".yml");}
    private static List<ItemStack> copy(ItemStack[] items){var list=new ArrayList<ItemStack>();for(var item:items)list.add(item==null?null:item.clone());return list;}
    private static ItemStack[] items(YamlConfiguration y,String key,int size)throws IOException{
        var list=y.getList(key);if(list==null||list.size()!=size)throw new IOException("Invalid "+key+" snapshot");
        ItemStack[] result=new ItemStack[size];
        for(int i=0;i<size;i++){Object item=list.get(i);if(item!=null&&!(item instanceof ItemStack))throw new IOException("Invalid item");result[i]=item==null?null:((ItemStack)item).clone();}
        return result;
    }
    private void write(UUID id,YamlConfiguration y)throws IOException{
        Path temp=folder.resolve(id+".tmp");y.save(temp.toFile());
        try{Files.move(temp,file(id),StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException ex){Files.move(temp,file(id));}
    }
    private YamlConfiguration read(UUID id)throws IOException{
        var y=new YamlConfiguration();
        try{y.load(file(id).toFile());}catch(org.bukkit.configuration.InvalidConfigurationException ex){throw new IOException(ex);}
        return y;
    }
    private void clearInventory(Player p){
        p.closeInventory();p.getInventory().clear();p.getEnderChest().clear();p.setItemOnCursor(null);
        p.setTotalExperience(0);p.setLevel(0);p.setExp(0);p.setFoodLevel(20);p.setSaturation(5);p.setExhaustion(0);
        p.setFireTicks(0);p.setFallDistance(0);p.setAbsorptionAmount(0);
        for(var effect:p.getActivePotionEffects())p.removePotionEffect(effect.getType());
    }
    private void reset(Player p)throws IOException{
        plugin.resetCharacterSession(p);clearInventory(p);
        store.replace(p.getUniqueId(),new Profile());plugin.applyAttributes(p);
        if(!p.isDead())p.setHealth(p.getMaxHealth());
        p.saveData();
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void death(PlayerDeathEvent e){
        Player p=e.getEntity();UUID id=p.getUniqueId();
        if(!LifeRules.shouldWipe(plugin.profile(p),mode()==LifeRules.Mode.PERMADEATH,p.getGameMode()==GameMode.SURVIVAL,eliminated(p)))return;
        try{
            var y=new YamlConfiguration();y.set("profile",store.snapshot(id));y.set("inventory",copy(p.getInventory().getContents()));
            y.set("ender",copy(p.getEnderChest().getContents()));y.set("cursor",p.getItemOnCursor());
            y.set("level",p.getLevel());y.set("exp",p.getExp());y.set("total-exp",p.getTotalExperience());y.set("time",System.currentTimeMillis());
            write(id,y);pending.add(id);
            // Do not emit any of the archived items into the world.
            e.setKeepInventory(false);e.getDrops().clear();e.getItemsToKeep().clear();e.setDroppedExp(0);
            e.setKeepLevel(false);e.setNewExp(0);e.setNewLevel(0);e.setNewTotalExp(0);
            p.sendMessage("§cPD death recorded. Your character is being wiped. /pd fresh to start again, or ask staff to void an unfair death before starting over.");
        }catch(IOException|RuntimeException ex){
            plugin.getLogger().severe("PD snapshot failed for "+id+": "+ex.getMessage());
            p.sendMessage("§cPD snapshot failed; staff must review this death.");
        }
    }
    public void reconcile(Player p){
        UUID id=p.getUniqueId();if(!pending.contains(id)||!p.isOnline()||p.isDead())return;
        if(!cleaned.contains(id)){
            try{reset(p);cleaned.add(id);}catch(IOException|RuntimeException ex){plugin.getLogger().severe("PD wipe pending for "+id+": "+ex.getMessage());}
        }
        if(p.getGameMode()!=GameMode.SPECTATOR)p.setGameMode(GameMode.SPECTATOR);
    }
    public void reconcileAll(){for(Player p:Bukkit.getOnlinePlayers())reconcile(p);}
    public boolean fresh(Player p){
        UUID id=p.getUniqueId();if(!pending.contains(id)||p.isDead()||!p.isOnline())return false;
        try{
            reset(p);Files.delete(file(id));pending.remove(id);cleaned.remove(id);
            p.setGameMode(GameMode.SURVIVAL);p.teleport(p.getWorld().getSpawnLocation());p.saveData();
            plugin.giveGuide(p);p.sendMessage("§aFresh character. Choose your race and first name. Your old character cannot be voided now.");return true;
        }catch(IOException|RuntimeException ex){cleaned.remove(id);plugin.getLogger().severe("PD fresh failed for "+id+": "+ex.getMessage());return false;}
    }
    public boolean voidDeath(Player p){
        UUID id=p.getUniqueId();if(!pending.contains(id)||p.isDead()||!p.isOnline())return false;
        try{
            var y=read(id);String snapshot=y.getString("profile");if(snapshot==null)throw new IOException("Missing profile snapshot");
            ItemStack[] inventory=items(y,"inventory",p.getInventory().getSize()),ender=items(y,"ender",p.getEnderChest().getSize());
            reset(p);store.restore(id,snapshot);plugin.applyAttributes(p);
            p.getInventory().setContents(inventory);p.getEnderChest().setContents(ender);p.setItemOnCursor(y.getItemStack("cursor"));
            p.setLevel(Math.max(0,y.getInt("level")));p.setExp((float)Math.max(0,Math.min(1,y.getDouble("exp"))));p.setTotalExperience(Math.max(0,y.getInt("total-exp")));
            p.setHealth(p.getMaxHealth());p.saveData();
            Files.delete(file(id));pending.remove(id);cleaned.remove(id);p.setGameMode(GameMode.SURVIVAL);p.saveData();
            p.sendMessage("§aStaff voided your PD death. Your original character and carried items are restored.");return true;
        }catch(IOException|RuntimeException ex){cleaned.remove(id);plugin.getLogger().severe("PD void failed for "+id+": "+ex.getMessage());return false;}
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void modeChange(PlayerGameModeChangeEvent e){if(eliminated(e.getPlayer())&&e.getNewGameMode()!=GameMode.SPECTATOR)e.setCancelled(true);}
    @EventHandler public void quit(PlayerQuitEvent e){cleaned.remove(e.getPlayer().getUniqueId());}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void command(PlayerCommandPreprocessEvent e){
        Player p=e.getPlayer();if(!eliminated(p))return;
        String label=e.getMessage().substring(1).split("\\s+",2)[0].toLowerCase(Locale.ROOT);
        if(label.startsWith("dragonuniverse:"))label=label.substring("dragonuniverse:".length());
        if(label.equals("dragonuniverse"))label="du";else if(label.equals("duguide"))label="tutorial";else if(label.equals("dragonadmin"))label="duadmin";
        var cmd=plugin.getCommand(label);if(cmd==null||allowed(p,cmd.getName()))return;
        e.setCancelled(true);p.sendMessage("§cPD death pending. /pd fresh to start a new character.");
    }
}
