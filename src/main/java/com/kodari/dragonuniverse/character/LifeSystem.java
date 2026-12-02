package com.kodari.dragonuniverse.character;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.*;
import java.util.Locale;

/** Main-thread enforcement, with spectator ownership stored across restarts. */
public final class LifeSystem implements Listener {
    private final DragonUniversePlugin plugin;
    public LifeSystem(DragonUniversePlugin plugin){this.plugin=plugin;}
    public LifeRules.Mode mode(){return LifeRules.mode(plugin.getConfig().getString("lives.mode","off"));}
    public int configured(){return plugin.getConfig().getInt("lives.maximum",3);}
    public int limit(){return LifeRules.limit(mode(),configured());}
    public boolean eliminated(Player p){return LifeRules.eliminated(plugin.profile(p),mode(),configured());}
    public String label(Player p){
        if(mode()==LifeRules.Mode.OFF)return "Lives: unlimited (disabled)";
        var profile=plugin.profile(p);
        if(!LifeRules.created(profile))return "Lives: starts after character creation";
        return "Lives: "+LifeRules.remaining(profile,mode(),configured())+"/"+limit()+(eliminated(p)?" | Eliminated":"");
    }
    public boolean setRemaining(Player p,int n){
        if(!LifeRules.setRemaining(plugin.profile(p),mode(),configured(),n))return false;
        plugin.saveProfile(p);reconcile(p);return true;
    }
    public boolean revive(Player p){
        if(!LifeRules.revive(plugin.profile(p)))return false;
        plugin.saveProfile(p);reconcile(p);return true;
    }
    public void reconcileAll(){for(Player p:Bukkit.getOnlinePlayers())reconcile(p);}
    public void reconcile(Player p){
        if(!p.isOnline()||p.isDead())return;
        var d=plugin.profile(p);
        if(eliminated(p)){
            if(p.getGameMode()!=GameMode.SPECTATOR){
                if(plugin.fusions().active(p))plugin.fusions().end(p,"lives exhausted");
                p.closeInventory();plugin.prepareFusion(p);plugin.base(p);
                d.livesSpectator=true;plugin.saveProfile(p);
                p.setGameMode(GameMode.SPECTATOR);
            }
        }else if(d.livesSpectator){
            // Only reverse a spectator restriction that this system owns.
            if(p.getGameMode()==GameMode.SPECTATOR)p.setGameMode(GameMode.SURVIVAL);
            if(p.getGameMode()!=GameMode.SPECTATOR){d.livesSpectator=false;plugin.saveProfile(p);}
        }
    }
    // Registered before fusion and tournament listeners, so a duel cannot disappear
    // before we read its exemption and an actual death consumes at most one life.
    @EventHandler(priority=EventPriority.LOWEST)
    public void death(PlayerDeathEvent e){
        Player p=e.getEntity();var d=plugin.profile(p);
        boolean exempt=plugin.getConfig().getBoolean("lives.exempt-duels",true)&&plugin.adventures().inDuel(p);
        if(!LifeRules.recordDeath(d,mode(),configured(),p.getGameMode()==GameMode.SURVIVAL,exempt))return;
        plugin.saveProfile(p);
        p.sendMessage(eliminated(p)?"§cYour final life is lost. Your character is archived; ask staff about revival.":"§e"+label(p));
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void modeChange(PlayerGameModeChangeEvent e){
        if(e.getNewGameMode()!=GameMode.SPECTATOR&&eliminated(e.getPlayer()))e.setCancelled(true);
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void command(PlayerCommandPreprocessEvent e){
        Player p=e.getPlayer();if(!eliminated(p))return;
        String label=e.getMessage().substring(1).split("\\s+",2)[0].toLowerCase(Locale.ROOT);
        if(label.startsWith("dragonuniverse:"))label=label.substring("dragonuniverse:".length());
        if(label.equals("dragonuniverse"))label="du";else if(label.equals("duguide"))label="tutorial";else if(label.equals("dragonadmin"))label="duadmin";
        var cmd=plugin.getCommand(label);if(cmd==null)return;
        if(allowed(p,cmd.getName()))return;
        e.setCancelled(true);p.sendMessage("§cYour character has no lives remaining. /lives");
    }
    public boolean allowed(Player p,String cmd){
        return !eliminated(p)||cmd.equals("lives")||cmd.equals("tutorial")||cmd.equals("duadmin")&&p.hasPermission("dragonuniverse.admin");
    }
}
