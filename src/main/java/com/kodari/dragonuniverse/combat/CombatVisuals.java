package com.kodari.dragonuniverse.combat;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;

/** Main-thread visual-only effects, with hard caps and no extra damage or terrain edits. */
final class CombatVisuals {
    private final DragonUniversePlugin plugin;
    private final Map<UUID,Orb> orbs=new HashMap<>();
    private long tick;
    private record Blast(ItemDisplay sphere,ItemDisplay ring,Location at,long start,double radius){}
    private final List<Blast> blasts=new ArrayList<>();
    private int impactBudget,chargeBudget;
    private static final class Orb {
        final ItemDisplay display;
        final Set<UUID> viewers=new HashSet<>();
        float lastScale=-1;
        Orb(ItemDisplay display){this.display=display;}
    }
    CombatVisuals(DragonUniversePlugin plugin){this.plugin=plugin;}
    void beginTick(long tick){
        this.tick=tick;
        impactBudget=Math.max(0,Math.min(192,plugin.getConfig().getInt("visual.impact-particle-budget",96)));
        chargeBudget=96;
        tickBlasts();
    }
    void clearCharge(UUID id){Orb o=orbs.remove(id);if(o!=null)o.display.remove();}
    void forgetViewer(UUID id){for(Orb orb:orbs.values())orb.viewers.remove(id);}
    void shutdown(){orbs.values().forEach(o->o.display.remove());orbs.clear();blasts.forEach(this::removeBlast);blasts.clear();}
    private static boolean loaded(Location at){
        return at.getWorld().isChunkLoaded(at.getBlockX()>>4,at.getBlockZ()>>4);
    }
    private Location chargeLocation(Player player,String id){
        Location eye=player.getEyeLocation();
        if(id.equals("spiritbomb"))return eye.add(0,1.3,0);
        if(id.equals("destructodisc"))return eye.add(0,.65,0);
        Vector forward=eye.getDirection();
        return eye.add(forward.multiply(.8)).add(0,-.35,0);
    }
    void charge(Player owner,String id,Color color,double progress){
        UUID uid=owner.getUniqueId();
        Location at=chargeLocation(owner,id);
        if(!loaded(at)){clearCharge(uid);return;}
        double scale=EnergyVisualMath.chargeScale(id,progress);
        if(id.equals("spiritbomb"))at.add(0,scale*.48,0);
        if(id.equals("spiritbomb")&&tick%4==0&&chargeBudget>=12){
            chargeBudget-=12;
            for(int i=0;i<12;i++){double angle=i*Math.PI/6+tick*.13;double y=(i%3-1)*scale*.4;
                at.getWorld().spawnParticle(Particle.END_ROD,at.clone().add(Math.cos(angle)*scale*.68,y,Math.sin(angle)*scale*.68),1,0,0,0,0);}
        }
        if(tick%4==0&&chargeBudget>=4){
            chargeBudget-=4;
            at.getWorld().spawnParticle(Particle.DUST,at,4,.18*scale,.18*scale,.18*scale,0,new Particle.DustOptions(color,(float)Math.max(.5,Math.min(2,scale))));
        }
        if(!plugin.getConfig().getBoolean("visual.energy-models",true)||!plugin.getConfig().getBoolean("visual.charge-models",true)){
            clearCharge(uid);return;
        }
        Orb orb=orbs.get(uid);
        if(orb!=null&&(!orb.display.isValid()||orb.display.getWorld()!=at.getWorld())){clearCharge(uid);orb=null;}
        int cap=Math.max(0,Math.min(32,plugin.getConfig().getInt("visual.max-charge-models",12)));
        if(orb!=null&&orbs.size()>cap){clearCharge(uid);return;}
        if(orb==null&&orbs.size()>=cap)return;
        if(orb==null&&tick%4!=0)return;
        if(orb==null||tick%8==0){
            Set<UUID> next=new HashSet<>();
            for(Player viewer:at.getWorld().getPlayers()){
                if(plugin.hasPack(viewer)&&viewer.getLocation().distanceSquared(at)<=2304
                    &&(uid.equals(viewer.getUniqueId())||viewer.canSee(owner)))next.add(viewer.getUniqueId());
            }
            if(next.isEmpty()){clearCharge(uid);return;}
            if(orb==null){
                // Use existing compact energy models. Never stretch a charging beam.
                String model=switch(id){case "spiritbomb","bigbangattack","destructodisc","burningattack","hellzonegrenade"->"energy_"+id;default->"energy_kiblast";};
                ItemStack stack=new ItemStack(Material.PAPER);var meta=stack.getItemMeta();
                meta.setItemModel(new NamespacedKey("dragonuniverse",model));stack.setItemMeta(meta);
                ItemDisplay display=at.getWorld().spawn(at,ItemDisplay.class,e->{
                    e.setPersistent(false);e.setGravity(false);e.setInvulnerable(true);e.setVisibleByDefault(false);
                    e.setItemStack(stack);e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                    e.setBrightness(new Display.Brightness(15,15));e.setViewRange(.75f);
                    e.setTeleportDuration(2);e.setInterpolationDuration(2);
                    e.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f((float)scale),new Quaternionf()));
                });
                orb=new Orb(display);orb.lastScale=(float)scale;orbs.put(uid,orb);
            }
            for(UUID viewerId:next)if(!orb.viewers.contains(viewerId)){Player viewer=Bukkit.getPlayer(viewerId);if(viewer!=null)viewer.showEntity(plugin,orb.display);}
            for(UUID viewerId:orb.viewers)if(!next.contains(viewerId)){Player viewer=Bukkit.getPlayer(viewerId);if(viewer!=null)viewer.hideEntity(plugin,orb.display);}
            orb.viewers.clear();orb.viewers.addAll(next);
        }
        if(orb==null)return;
        if(orb.display.getLocation().distanceSquared(at)>.0025)orb.display.teleport(at);
        if(Math.abs(orb.lastScale-scale)>.025){
            orb.display.setInterpolationDelay(0);
            orb.display.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f((float)scale),new Quaternionf()));
            orb.lastScale=(float)scale;
        }
    }
    private void removeBlast(Blast blast){blast.sphere.remove();blast.ring.remove();}
    private ItemDisplay blastModel(Location at,String model,Set<Player> viewers){
        ItemStack stack=new ItemStack(Material.PAPER);var meta=stack.getItemMeta();
        meta.setItemModel(new NamespacedKey("dragonuniverse",model));stack.setItemMeta(meta);
        ItemDisplay display=at.getWorld().spawn(at,ItemDisplay.class,e->{
            e.setPersistent(false);e.setGravity(false);e.setInvulnerable(true);e.setVisibleByDefault(false);
            e.setItemStack(stack);e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            e.setBrightness(new Display.Brightness(15,15));e.setViewRange(1.5f);e.setInterpolationDuration(2);
            e.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(.5f),new Quaternionf()));
        });
        for(Player viewer:viewers)viewer.showEntity(plugin,display);
        return display;
    }
    void spiritImpact(Player owner,Location at,Color color,double radius){
        if(!loaded(at)||radius<=0||!plugin.getConfig().getBoolean("visual.cinematic-impacts",true))return;
        World world=at.getWorld();
        world.playSound(at,"minecraft:entity.generic.explode",1.8f,.55f);
        world.playSound(at,"minecraft:entity.warden.sonic_boom",.8f,.65f);
        if(impactBudget>=12){impactBudget-=12;world.spawnParticle(Particle.END_ROD,at,8,radius*.25,radius*.25,radius*.25,.2);world.spawnParticle(Particle.CLOUD,at,4,1,.4,1,.15);}
        if(!plugin.getConfig().getBoolean("visual.energy-models",true)||blasts.size()>=4){impact(at,color,radius*radius,true);return;}
        Set<Player> viewers=new HashSet<>();
        for(Player viewer:world.getPlayers())if(plugin.hasPack(viewer)&&viewer.getLocation().distanceSquared(at)<=4096&&(viewer.equals(owner)||viewer.canSee(owner)))viewers.add(viewer);
        if(viewers.isEmpty()){impact(at,color,radius*radius,true);return;}
        ItemDisplay sphere=blastModel(at,"energy_spiritbomb",viewers);
        ItemDisplay ring=blastModel(at,"energy_spiritshockwave",viewers);
        blasts.add(new Blast(sphere,ring,at.clone(),tick,radius));
    }
    private void tickBlasts(){
        for(var it=blasts.iterator();it.hasNext();){
            Blast b=it.next();long age=tick-b.start;
            if(age>=16||!loaded(b.at)||!b.sphere.isValid()||!b.ring.isValid()||!plugin.getConfig().getBoolean("visual.energy-models",true)||!plugin.getConfig().getBoolean("visual.cinematic-impacts",true)){removeBlast(b);it.remove();continue;}
            if(age%2!=0)continue;
            double p=age/16.0;
            float size=(float)(b.radius*1.6*(p<.55?(.15+p/.55*.85):Math.max(.05,(1-p)/.45)));
            float wave=(float)(b.radius*2.15*(.12+.88*p));
            b.sphere.setInterpolationDelay(0);
            b.sphere.setTransformation(new Transformation(new Vector3f(),new Quaternionf().rotateY((float)p*2),new Vector3f(size),new Quaternionf()));
            b.ring.setInterpolationDelay(0);
            b.ring.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(wave,.65f,wave),new Quaternionf()));
            if(impactBudget>=8){impactBudget-=8;for(int i=0;i<8;i++){double angle=i*Math.PI/4+p*2;double r=wave*.48;
                b.at.getWorld().spawnParticle(Particle.END_ROD,b.at.clone().add(Math.cos(angle)*r,.2,Math.sin(angle)*r),1,0,0,0,0);}}
        }
    }
    void impact(Location at,Color color,double power,boolean terrain){
        if(!plugin.getConfig().getBoolean("visual.cinematic-impacts",true)||!loaded(at)||impactBudget<8)return;
        World world=at.getWorld();double radius=EnergyVisualMath.impactRadius(power);
        int points=Math.min(12,impactBudget-4);
        impactBudget-=points+4;
        var dust=new Particle.DustOptions(color,1.15f);
        // Ring uses no explosion entity and never changes blocks or causes damage.
        for(int i=0;i<points;i++){
            double angle=2*Math.PI*i/points;
            Location point=at.clone().add(radius*Math.cos(angle),terrain?.15:radius*Math.sin(angle)*.35,radius*Math.sin(angle));
            world.spawnParticle(Particle.DUST,point,1,0,0,0,0,dust);
        }
        world.spawnParticle(Particle.ELECTRIC_SPARK,at,4,.25,.25,.25,.08);
    }
}
