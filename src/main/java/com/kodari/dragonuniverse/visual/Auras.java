package com.kodari.dragonuniverse.visual;

import org.bukkit.*;
import org.bukkit.entity.Player;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;
import com.kodari.dragonuniverse.DragonUniversePlugin;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.text.Component;
import java.time.Duration;

public final class Auras {
    private final DragonUniversePlugin plugin;
    private final Map<UUID,Integer> bursts=new HashMap<>();
    private long tick;
    public Auras(DragonUniversePlugin plugin){this.plugin=plugin;}
    public void begin(Player p,String form){
        bursts.put(p.getUniqueId(),24);
        p.showTitle(Title.title(Component.text(form.replace('_',' ').toUpperCase(java.util.Locale.ROOT)),Component.text("Power awakened"),Title.Times.times(Duration.ofMillis(100),Duration.ofMillis(900),Duration.ofMillis(300))));
        p.playSound(p.getLocation(),"dragonuniverse:transform",1,1);
        p.playSound(p.getLocation(),Sound.ENTITY_LIGHTNING_BOLT_THUNDER,.3f,1.4f);
    }
    public void clear(UUID id){bursts.remove(id);}
    public void tick(){
        tick++;int interval=Math.max(4,Math.min(20,plugin.getConfig().getInt("visual.aura-interval",8)));if(tick%interval!=0)return;
        if(!plugin.getConfig().getBoolean("visual.auras",true)){bursts.clear();return;}
        for(Player p:Bukkit.getOnlinePlayers()){
            UUID id=p.getUniqueId();var profile=plugin.profile(p);String f=profile.form;boolean boosted=profile.kaioken>0;
            if(p.isDead()||p.getGameMode()==GameMode.SPECTATOR||plugin.fusions().legs(p)||f.equals("base")&&!boosted){bursts.remove(id);continue;}
            int burst=bursts.getOrDefault(id,0);if(burst>0){if(burst<=interval)bursts.remove(id);else bursts.put(id,burst-interval);}
            Color color=switch(f){case "super_saiyan","super_saiyan_2","super_saiyan_3"->Color.fromRGB(0xFFC52D);case "kaioken","super_saiyan_4","super_saiyan_god"->Color.fromRGB(0xF74238);case "ultra_instinct"->Color.fromRGB(0xE2E9F5);case "ultra_instinct_sign"->Color.fromRGB(0xA7C9F0);case "great_ape"->Color.fromRGB(0x9C653A);case "legendary_super_saiyan"->Color.fromRGB(0x8EFF36);case "ultra_ego"->Color.fromRGB(0xBA55EF);case "super_saiyan_blue"->Color.fromRGB(0x30C8FF);case "namekian_awakening"->Color.fromRGB(0x69E350);case "majin_awakening"->Color.fromRGB(0xEF6ABC);case "final_form"->Color.fromRGB(0xAF69F1);case "beast"->Color.fromRGB(0xE2D6FF);case "orange_namekian"->Color.fromRGB(0xFF881E);case "pure_majin"->Color.fromRGB(0xFA398A);case "android_super"->Color.fromRGB(0x4FF0DA);case "golden_frieza"->Color.fromRGB(0xFFD43F);case "black_frieza"->Color.fromRGB(0x674A91);default->Color.fromRGB(0xD5EDFF);};
            if(f.equals("base")&&boosted)color=Color.fromRGB(0xF74238);
            Location origin=p.getLocation();int count=burst>0?10:Math.max(1,Math.min(8,plugin.getConfig().getInt("visual.aura-particles",4)));
            for(int i=0;i<count;i++){double a=i*2*Math.PI/count+tick*.19;double y=.2+((i*7+tick)%18)/10.0;double radius=(burst>0?.95:.6)*(1.12-y*.22);Location point=origin.clone().add(Math.cos(a)*radius,y,Math.sin(a)*radius);p.getWorld().spawnParticle(Particle.DUST,point,1,0,0,0,0,new Particle.DustOptions(color,burst>0?1.6f:1.15f));}
            if(boosted&&!f.equals("base")){for(int i=0;i<5;i++){double a=i*2*Math.PI/5-tick*.16;p.getWorld().spawnParticle(Particle.DUST,origin.clone().add(Math.cos(a)*.95,.4+((i*3+tick)%14)/10.0,Math.sin(a)*.95),1,0,0,0,0,new Particle.DustOptions(Color.fromRGB(0xFF3333),1.25f));}}
            if(burst>0||f.equals("super_saiyan_2")||f.equals("super_saiyan_3")||f.equals("ultra_instinct"))p.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,origin.clone().add(0,1,0),burst>0?10:3,.5,.75,.5,.05);
        }
    }
}
