package com.kodari.dragonuniverse.combat;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.Stats;
import com.kodari.dragonuniverse.form.Forms;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;
import java.util.*;

/** One valid airborne melee hit arms a bounded, collision-confirmed terrain finisher. */
final class GroundSlams {
    private final DragonUniversePlugin plugin;
    private final TerrainDamage terrain;
    private final CombatVisuals effects;
    private final Map<UUID,Long> armed=new HashMap<>(), cooldowns=new HashMap<>();
    private final Map<UUID,Fall> falls=new HashMap<>();
    private long tick;
    private static final class Fall {
        final UUID owner,target,world;
        final double power;
        final long expires;
        Location origin;
        Fall(Player owner,LivingEntity target,double power,long tick){
            this.owner=owner.getUniqueId();this.target=target.getUniqueId();world=owner.getWorld().getUID();
            this.power=power;expires=tick+SlamRules.MAX_FALL_TICKS;
        }
    }
    GroundSlams(DragonUniversePlugin plugin,TerrainDamage terrain,CombatVisuals effects){
        this.plugin=plugin;this.terrain=terrain;this.effects=effects;
    }
    private boolean normal(Player p){
        return p!=null&&p.isOnline()&&!p.isDead()&&p.getGameMode()==GameMode.SURVIVAL
            &&plugin.profile(p).race!=null&&!plugin.fusions().active(p)&&!plugin.adventures().inDuel(p);
    }
    private boolean validTarget(Player p,LivingEntity target){
        if(target==null||!target.isValid()||target.isDead()||target.getWorld()!=p.getWorld()
            ||target.isInsideVehicle()||target.isGliding()||target.isInWater())return false;
        if(target instanceof Player q){
            return q.isOnline()&&q.getGameMode()==GameMode.SURVIVAL&&!q.isFlying()&&!plugin.fusions().active(q)
                &&p.canSee(q)&&plugin.adventures().canInteractCombat(p.getUniqueId(),q.getUniqueId());
        }
        return true;
    }
    private static boolean loaded(Location l){
        return l.getWorld().isChunkLoaded(l.getBlockX()>>4,l.getBlockZ()>>4);
    }
    boolean arm(Player p){
        if(!normal(p))return false;
        UUID id=p.getUniqueId();
        if(!plugin.getConfig().getBoolean("combat.ground-slam",true)){
            p.sendMessage("Ground slam is disabled.");return false;
        }
        if(plugin.profile(p).stamina<SlamRules.STAMINA||cooldowns.getOrDefault(id,0L)>tick){
            p.sendMessage("Ground slam needs 20 stamina and a 6s cooldown.");return false;
        }
        armed.put(id,tick+SlamRules.ARM_TICKS);
        p.sendMessage("Ground slam armed: strike an airborne target while you are airborne within 5 seconds.");
        return true;
    }
    void cancelArm(UUID id){armed.remove(id);}
    boolean hit(Player p,LivingEntity target){
        UUID id=p.getUniqueId(),targetId=target.getUniqueId();
        if(armed.getOrDefault(id,0L)<=tick||!normal(p)||!plugin.getConfig().getBoolean("combat.ground-slam",true)
            ||cooldowns.getOrDefault(id,0L)>tick||p.isOnGround()||target.isOnGround()
            ||!validTarget(p,target)||p.getLocation().distanceSquared(target.getLocation())>25
            ||!p.hasLineOfSight(target)||!loaded(target.getLocation())||falls.size()>=SlamRules.MAX_ACTIVE
            ||falls.containsKey(targetId)||falls.values().stream().anyMatch(f->f.owner.equals(id)))return false;
        var profile=plugin.profile(p);
        if(profile.stamina<SlamRules.STAMINA)return false;
        profile.stamina-=SlamRules.STAMINA;
        armed.remove(id);cooldowns.put(id,tick+SlamRules.COOLDOWN_TICKS);
        falls.put(targetId,new Fall(p,target,SlamRules.power(Stats.melee(profile),Forms.multiplier(profile)),tick));
        // Apply velocity in the next simulation tick, after ordinary melee knockback.
        p.sendMessage("Ground slam!");
        return true;
    }
    void clear(UUID id){
        armed.remove(id);
        falls.values().removeIf(f->f.owner.equals(id)||f.target.equals(id));
    }
    void shutdown(){armed.clear();cooldowns.clear();falls.clear();}
    void tick(long tick){
        this.tick=tick;
        if(!plugin.getConfig().getBoolean("combat.ground-slam",true)){armed.clear();falls.clear();return;}
        if(!armed.isEmpty())armed.values().removeIf(until->until<=tick);
        if(tick%20==0)cooldowns.values().removeIf(until->until<=tick);
        if(falls.isEmpty())return;
        for(Fall fall:new ArrayList<>(falls.values())){
            if(falls.get(fall.target)!=fall)continue;
            Player owner=Bukkit.getPlayer(fall.owner);
            Entity entity=Bukkit.getEntity(fall.target);
            if(!(entity instanceof LivingEntity target)||!normal(owner)||!validTarget(owner,target)
                ||!owner.getWorld().getUID().equals(fall.world)||tick>=fall.expires){
                falls.remove(fall.target,fall);continue;
            }
            Location at=target.getLocation();
            if(!loaded(at)||owner.getLocation().distanceSquared(at)>32*32){
                falls.remove(fall.target,fall);continue;
            }
            if(fall.origin==null){
                if(target.isOnGround()||owner.getLocation().distanceSquared(at)>36||!owner.hasLineOfSight(target)){
                    falls.remove(fall.target,fall);continue;
                }
                fall.origin=at.clone();
                target.setVelocity(new Vector(0,SlamRules.downwardVelocity(fall.power),0));
                continue;
            }
            if(!SlamRules.withinFall(fall.origin.distanceSquared(at))){
                falls.remove(fall.target,fall);continue;
            }
            if(!target.isOnGround())continue;
            falls.remove(fall.target,fall);
            if(!SlamRules.landed(true,fall.origin.getY(),at.getY()))continue;
            Location ground=at.clone().subtract(0,.15,0);
            if(!loaded(ground)||ground.getBlockY()<at.getWorld().getMinHeight()||ground.getBlockY()>=at.getWorld().getMaxHeight()||ground.getBlock().isPassable())continue;
            effects.impact(at,Color.fromRGB(0xE9CA8F),fall.power,true);
            at.getWorld().playSound(at,Sound.ENTITY_GENERIC_EXPLODE,.45f,.85f);
            // Shared terrain budget: normal protection hooks and permanent block rules.
            terrain.impact(owner,ground,"groundslam",fall.power,false,new Vector(0,-1,0));
        }
    }
}
