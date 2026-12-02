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
    public static final String WARNING="PERMANENT DEATH | ONE LIFE | DEATH OR LOGOUT = WIPE";
    public static final String OFF_TITLE="PD OFF...";
    public static final String OFF_SUBTITLE="You can rest, for now...";
    private final DragonUniversePlugin plugin;
    private final BossBar bar;
    public PdWarning(DragonUniversePlugin plugin){
        this.plugin=plugin;
        bar=Bukkit.createBossBar(WARNING,BarColor.RED,BarStyle.SOLID);
        bar.setProgress(1);bar.setVisible(false);
    }
    private boolean enabled(){return plugin.getConfig().getBoolean("permanent-death.enabled",false);}
    private void announce(Player p,boolean active){
        var title=Component.text(active?"PERMANENT DEATH":OFF_TITLE,active?NamedTextColor.DARK_RED:NamedTextColor.GRAY);
        var subtitle=Component.text(active?"One life. Death or leaving ends your story.":OFF_SUBTITLE,active?NamedTextColor.RED:NamedTextColor.DARK_GRAY);
        p.showTitle(Title.title(title,subtitle,Title.Times.times(Duration.ofMillis(500),Duration.ofSeconds(5),Duration.ofMillis(1500))));
        p.playSound(p.getLocation(),active?Sound.ENTITY_WITHER_SPAWN:Sound.BLOCK_NOTE_BLOCK_CHIME,active?.65f:.4f,active?.65f:.5f);
        if(active)p.spawnParticle(Particle.DUST,p.getLocation().add(0,1.1,0),24,.55,.65,.55,0,new Particle.DustOptions(Color.fromRGB(0xB00020),1.25f));
        p.sendMessage(active?"§4§lPERMANENT DEATH §8» §cOne life. Death, logout, kicks and timeouts wipe completed Survival characters.":"§7PD OFF... §8You can rest, for now... §7Normal deaths and disconnects no longer cause wipes.");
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
