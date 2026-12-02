package com.kodari.dragonuniverse.visual;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import org.bukkit.*;
import org.bukkit.boss.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import java.time.Duration;

/** One shared red bar, no recurring particle emissions or potion effects. */
public final class PdWarning implements Listener {
    public static final String WARNING="PERMANENT DEATH ACTIVE | DEATH OR LOGOUT = WIPE";
    private final DragonUniversePlugin plugin;
    private final BossBar bar;
    public PdWarning(DragonUniversePlugin plugin){
        this.plugin=plugin;
        bar=Bukkit.createBossBar(WARNING,BarColor.RED,BarStyle.SOLID);
        bar.setProgress(1);bar.setVisible(false);
    }
    private boolean enabled(){return plugin.getConfig().getBoolean("permanent-death.enabled",false);}
    private void announce(Player p,boolean active){
        var title=Component.text(active?"PERMANENT DEATH":"PD DISABLED",active?NamedTextColor.DARK_RED:NamedTextColor.GREEN);
        var subtitle=Component.text(active?"Death or disconnect wipes your character.":"Unlimited lives restored.",active?NamedTextColor.RED:NamedTextColor.WHITE);
        p.showTitle(Title.title(title,subtitle,Title.Times.times(Duration.ofMillis(200),Duration.ofSeconds(5),Duration.ofSeconds(1))));
        p.playSound(p.getLocation(),active?Sound.ENTITY_WITHER_SPAWN:Sound.BLOCK_NOTE_BLOCK_CHIME,.65f,active?.8f:1.2f);
        if(active)p.spawnParticle(Particle.DUST,p.getLocation().add(0,1.1,0),24,.55,.65,.55,0,new Particle.DustOptions(Color.fromRGB(0xB00020),1.25f));
        p.sendMessage(active?"§4§lPD ACTIVE §cDeath, logout, kicks and timeouts wipe completed Survival characters.":"§aPD disabled. Normal deaths and leaving are safe.");
    }
    public void sync(boolean effect){
        boolean active=enabled();bar.setVisible(active);
        if(!active)bar.removeAll();
        for(Player p:Bukkit.getOnlinePlayers()){
            if(active)bar.addPlayer(p);
            if(effect)announce(p,active);
        }
    }
    @EventHandler public void join(PlayerJoinEvent e){if(enabled()){bar.setVisible(true);bar.addPlayer(e.getPlayer());announce(e.getPlayer(),true);}}
    @EventHandler public void quit(PlayerQuitEvent e){bar.removePlayer(e.getPlayer());}
    public void shutdown(){bar.removeAll();bar.setVisible(false);}
}
