package com.kodari.dragonuniverse.visual;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.kodari.dragonuniverse.DragonUniversePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Only textures are copied; the player's identity and UUID are retained. */
public final class TransformationSkins {
    private final DragonUniversePlugin plugin;
    private record Cached(ProfileProperty texture,long expires){}
    private final Map<String,Cached> cache=new HashMap<>();
    private final Map<String,CompletableFuture<ProfileProperty>> pending=new HashMap<>();
    private final Map<UUID,PlayerProfile> originals=new HashMap<>();
    private final Map<UUID,Object> requests=new HashMap<>();
    private final Set<UUID> changed=new HashSet<>();
    public TransformationSkins(DragonUniversePlugin plugin){this.plugin=plugin;}
    public void apply(Player p,String form){
        UUID id=p.getUniqueId();
        String name=plugin.getConfig().getString("transformation-skins.usernames."+form,"");
        if(!plugin.getConfig().getBoolean("transformation-skins.enabled",true)||name.isBlank()){restore(p);return;}
        if(!name.matches("[A-Za-z0-9_]{3,16}")){restore(p);plugin.getLogger().warning("Invalid skin username for "+form);return;}
        // Restore the base appearance before a different lookup; never leave an old form's skin active.
        Object token=new Object();requests.put(id,token);
        originals.putIfAbsent(id,p.getPlayerProfile().clone());
        String key=name.toLowerCase(Locale.ROOT);
        Cached existing=cache.get(key);
        if(existing!=null&&existing.expires>System.currentTimeMillis()){finish(p,form,token,existing.texture);return;}
        if(!pending.containsKey(key)){
            PlayerProfile lookup=Bukkit.createProfile(name);
            CompletableFuture<ProfileProperty> result=new CompletableFuture<>();pending.put(key,result);
            Bukkit.getScheduler().runTaskAsynchronously(plugin,()->{
                ProfileProperty texture=null;
                try{lookup.complete(true);texture=lookup.getProperties().stream().filter(prop->prop.getName().equals("textures")&&prop.getSignature()!=null).findFirst().orElse(null);}
                catch(RuntimeException ex){plugin.getLogger().warning("Skin lookup failed: "+name+" ("+ex.getMessage()+")");}
                result.complete(texture);
            });
            // Return to the server thread before touching player objects or maps.
            result.whenComplete((texture,error)->{if(plugin.isEnabled())Bukkit.getScheduler().runTask(plugin,()->{pending.remove(key,result);cache.put(key,new Cached(texture,System.currentTimeMillis()+(texture==null?60_000:3_600_000)));});});
        }
        pending.get(key).whenComplete((texture,error)->{if(plugin.isEnabled())Bukkit.getScheduler().runTask(plugin,()->finish(p,form,token,error==null?texture:null));});
    }
    private void finish(Player p,String form,Object token,ProfileProperty texture){
        UUID id=p.getUniqueId();if(!p.isOnline()||requests.get(id)!=token||!com.kodari.dragonuniverse.form.Kaioken.skin(plugin.profile(p)).equals(form))return;
        requests.remove(id);
        if(texture==null){plugin.getLogger().warning("No signed skin textures for form "+form+" (configured account: "+plugin.getConfig().getString("transformation-skins.usernames."+form,"")+") for "+p.getName());restore(p);p.sendMessage("Transformation active, but its skin is unavailable: check server profile lookup/network.");return;}
        PlayerProfile profile=p.getPlayerProfile().clone();profile.removeProperty("textures");profile.setProperty(texture);
        try{p.setPlayerProfile(profile);changed.add(id);}catch(RuntimeException ex){restore(p);plugin.getLogger().warning("Could not apply transformation skin: "+ex.getMessage());}
    }
    public void restore(Player p){
        UUID id=p.getUniqueId();requests.remove(id);PlayerProfile original=originals.remove(id);
        if(changed.remove(id)&&original!=null){try{PlayerProfile current=p.getPlayerProfile().clone();current.removeProperty("textures");original.getProperties().stream().filter(prop->prop.getName().equals("textures")).forEach(current::setProperty);p.setPlayerProfile(current);}catch(RuntimeException ex){plugin.getLogger().warning("Could not restore skin for "+p.getName()+": "+ex.getMessage());}}
    }
}
