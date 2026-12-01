package com.kodari.dragonuniverse.dragonball;
import com.kodari.dragonuniverse.DragonUniversePlugin;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class DragonBalls implements Listener {
    private final DragonUniversePlugin plugin; private final NamespacedKey key;
    public DragonBalls(DragonUniversePlugin plugin){this.plugin=plugin;key=new NamespacedKey(plugin,"dragon_ball");}
    public ItemStack ball(int n){var i=new ItemStack(Material.PAPER);var m=i.getItemMeta();m.displayName(Component.text(n+"-Star Dragon Ball"));m.setItemModel(new org.bukkit.NamespacedKey("dragonuniverse","dragon_ball_"+n));m.getPersistentDataContainer().set(key,PersistentDataType.INTEGER,n);i.setItemMeta(m);return i;}
    public Integer number(ItemStack i){return i==null||!i.hasItemMeta()?null:i.getItemMeta().getPersistentDataContainer().get(key,PersistentDataType.INTEGER);}
    @EventHandler public void drop(EntityDeathEvent e){if(plugin.isCampaignBoss(e.getEntity()))return;Player p=e.getEntity().getKiller();if(p==null||!(e.getEntity() instanceof Monster)||plugin.profile(p).race==null)return;double chance=Math.max(0,Math.min(1,plugin.getConfig().getDouble("dragon-event.drop-chance",.005)));if(ThreadLocalRandom.current().nextDouble()<chance)e.getDrops().add(ball(ThreadLocalRandom.current().nextInt(1,8)));}
    private void cinematic(Location loc){
        World world=loc.getWorld();if(world==null)return;new org.bukkit.scheduler.BukkitRunnable(){int age=0;public void run(){if(++age>45||!world.isChunkLoaded(loc.getBlockX()>>4,loc.getBlockZ()>>4)){cancel();return;}for(int i=0;i<30;i++){double t=i*.21+age*.12;Location at=loc.clone().add(Math.cos(t)*2.1,1+i*.16,Math.sin(t)*2.1);world.spawnParticle(Particle.DUST,at,1,0,0,0,0,new Particle.DustOptions(Color.fromRGB(0x35C95C),1.8f));if(i%6==0)world.spawnParticle(Particle.END_ROD,at,1,0,0,0,.01);}if(age==1)world.playSound(loc,Sound.ENTITY_ENDER_DRAGON_GROWL,.7f,1.3f);}}.runTaskTimer(plugin,0,2);
    }
    public void command(Player p,String[] args){
        var profile=plugin.profile(p);if(args.length==2&&args[0].equalsIgnoreCase("spawn")&&p.hasPermission("dragonuniverse.admin")){try{int n=Integer.parseInt(args[1]);if(n<1||n>7)throw new NumberFormatException();if(!p.getInventory().addItem(ball(n)).isEmpty())p.sendMessage("Inventory full.");}catch(NumberFormatException e){p.sendMessage("/dragonball spawn <1-7>");}return;}
        if(plugin.fusions().active(p)||plugin.adventures().inDuel(p)||p.getGameMode()!=GameMode.SURVIVAL){p.sendMessage("Wishes require an unfused survival character outside a duel.");return;}
        if(profile.race==null){p.sendMessage("Choose a race first.");return;}
        int[] slots=new int[8];Arrays.fill(slots,-1);var inv=p.getInventory();for(int i=0;i<36;i++){Integer n=number(inv.getItem(i));if(n!=null&&n>=1&&n<=7)slots[n]=i;}
        var missing=new ArrayList<Integer>();for(int n=1;n<=7;n++)if(slots[n]<0)missing.add(n);
        if(args.length!=2||!args[0].equalsIgnoreCase("wish")){p.sendMessage("Missing stars: "+missing+" | /dragonball wish potential|restore|training");return;}
        String wish=args[1].toLowerCase(Locale.ROOT);if(!Set.of("potential","restore","training").contains(wish)){p.sendMessage("Unknown wish.");return;}if(!missing.isEmpty()){p.sendMessage("Missing stars: "+missing);return;}
        for(int n=1;n<=7;n++){int slot=slots[n];var i=inv.getItem(slot);if(i.getAmount()==1)inv.clear(slot);else i.setAmount(i.getAmount()-1);}
        switch(wish){case "potential" -> profile.grantPoints(5);case "restore" -> {profile.ki=profile.maxKi();profile.stamina=profile.maxStamina();p.setHealth(p.getMaxHealth());}case "training" -> profile.reward(300);}
        plugin.saveProfile(p);p.getWorld().spawnParticle(Particle.END_ROD,p.getLocation().add(0,1,0),75,1,1,1,.05);p.getWorld().playSound(p.getLocation(),"dragonuniverse:wish",1,1);Bukkit.broadcast(Component.text(p.getName()+" made a Dragon Ball wish!"));cinematic(p.getLocation().clone());plugin.shenron(p.getLocation().clone());
    }
}
