package com.kodari.dragonuniverse.combat;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.util.Vector;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;

/** Permanent impacts; every edited block is independently checked. Debris is cosmetic only. */
public final class TerrainDamage {
    private final DragonUniversePlugin plugin;
    private int budget=24;
    private int debrisBudget;
    private long tick;
    private record Debris(BlockDisplay display,Location origin,Vector velocity,long started){}
    private final List<Debris> debris=new ArrayList<>();
    private static final class Crater {
        final UUID owner; final Location center; final double power; final Iterator<TerrainGeometry.Offset> offsets; int remaining;
        Crater(Player owner,Location center,double power,int radius,int remaining){this.owner=owner.getUniqueId();this.center=center.clone();this.power=power;this.remaining=remaining;this.offsets=TerrainGeometry.offsets(TerrainGeometry.Shape.CRATER,radius).iterator();}
    }
    private final ArrayDeque<Crater> craters=new ArrayDeque<>();
    private static final Set<Material> SAFE=EnumSet.of(Material.DIRT,Material.GRASS_BLOCK,Material.COARSE_DIRT,Material.STONE,Material.COBBLESTONE,Material.SAND,Material.RED_SAND,Material.GRAVEL,Material.NETHERRACK,Material.DEEPSLATE,Material.TUFF);
    public TerrainDamage(DragonUniversePlugin plugin){this.plugin=plugin;}
    public void resetBudget(){
        tick++;
        var c=plugin.getConfig();
        budget=Math.max(0,Math.min(64,c.getInt("terrain.max-per-tick",24)));
        debrisBudget=Math.max(0,Math.min(16,c.getInt("terrain.debris-per-tick",8)));
        int cap=Math.max(0,Math.min(32,c.getInt("terrain.debris-max",24)));
        for(var it=debris.iterator();it.hasNext();){
            Debris d=it.next();long age=tick-d.started;
            if(!d.display.isValid()||age>=24||!c.getBoolean("terrain.debris",true)||debris.size()>cap){
                d.display.remove();it.remove();continue;
            }
            if(age%2!=0)continue;
            Location at=d.origin.clone().add(d.velocity.clone().multiply(age)).add(0,-.035*age*age,0);
            if(!loaded(at)||at.getY()<at.getWorld().getMinHeight()||at.getY()>=at.getWorld().getMaxHeight()){
                d.display.remove();it.remove();continue;
            }
            d.display.teleport(at);
        }
        tickCraters();
    }
    public boolean enabled(World w){var c=plugin.getConfig();return c.getBoolean("terrain.enabled",true)&&(c.getBoolean("terrain.all-worlds",true)?!c.getStringList("terrain.excluded-worlds").contains(w.getName()):c.getStringList("terrain.worlds").contains(w.getName()));}
    private static boolean loaded(Location at){
        return at.getWorld().isChunkLoaded(at.getBlockX()>>4,at.getBlockZ()>>4);
    }
    private static boolean nearArena(Location arena,Location at){
        return arena!=null&&arena.getWorld()==at.getWorld()&&arena.distanceSquared(at)<=45*45;
    }
    private boolean eligible(Block block,Set<String> allowed,Location arenaA,Location arenaB){
        Location at=block.getLocation();
        return SAFE.contains(block.getType())&&allowed.contains(block.getType().name())
            &&!nearArena(arenaA,at)&&!nearArena(arenaB,at)&&block.getWorld().getWorldBorder().isInside(at.add(.5,.5,.5));
    }
    private boolean remove(Player owner,Block block,BlockData before){
        BlockBreakEvent event=new BlockBreakEvent(block,owner);
        event.setDropItems(false);event.setExpToDrop(0);
        Bukkit.getPluginManager().callEvent(event);
        if(event.isCancelled()||!loaded(block.getLocation())||!block.getBlockData().equals(before))return false;
        block.setType(Material.AIR,false);
        return true;
    }
    public boolean impact(Player owner,Location center,String ability,double power,boolean beam,Vector direction){
        var w=center.getWorld();var c=plugin.getConfig();
        if(owner.isDead()||!owner.isOnline()||owner.getWorld()!=w||plugin.adventures().inDuel(owner)||budget<=0||!enabled(w)
            ||(owner.getGameMode()!=GameMode.SURVIVAL&&owner.getGameMode()!=GameMode.CREATIVE)||!c.getBoolean("terrain.abilities."+ability,true)
            ||!loaded(center)||!Double.isFinite(power)||power<=0)return false;
        int radius=TerrainGeometry.radius(c.getInt("terrain.radius",2),power);
        int limit=TerrainGeometry.limit(c.getInt("terrain.max-per-impact",24),power);
        if(limit==0)return false;
        Set<String> allowed=new HashSet<>(c.getStringList("terrain.materials"));
        Location arenaA=c.getLocation("adventure.arena-a"),arenaB=c.getLocation("adventure.arena-b");
        var hit=center.getBlock();
        // Never excavate around a forbidden/cancelled initial collision.
        if(!eligible(hit,allowed,arenaA,arenaB))return false;
        BlockData initial=hit.getBlockData();budget--;
        if(!remove(owner,hit,initial))return false;
        emitDebris(hit.getLocation(),initial,new TerrainGeometry.Offset(0,0,0),power);
        int attempts=1;
        var shape=c.getBoolean("terrain.shaped-impacts",true)
            ?TerrainGeometry.shape(beam,direction.getX(),direction.getY(),direction.getZ())
            :TerrainGeometry.Shape.SPHERE;
        int ox=center.getBlockX(),oy=center.getBlockY(),oz=center.getBlockZ();
        for(var offset:TerrainGeometry.offsets(shape,radius)){
            if(attempts>=limit||budget<=0)break;
            if(offset.x()==0&&offset.y()==0&&offset.z()==0)continue;
            int x=ox+offset.x(),y=oy+offset.y(),z=oz+offset.z();
            if(y<w.getMinHeight()||y>=w.getMaxHeight()||!w.isChunkLoaded(x>>4,z>>4))continue;
            Block block=w.getBlockAt(x,y,z);
            if(!eligible(block,allowed,arenaA,arenaB))continue;
            attempts++;budget--;BlockData data=block.getBlockData();
            if(remove(owner,block,data))emitDebris(block.getLocation(),data,offset,power);
        }
        return loaded(center)&&center.getBlock().isPassable();
    }
    private boolean craterAllowed(Player owner,Location center){
        return owner!=null&&owner.isOnline()&&!owner.isDead()&&owner.getWorld()==center.getWorld()
            &&(owner.getGameMode()==GameMode.SURVIVAL||owner.getGameMode()==GameMode.CREATIVE)
            &&!plugin.adventures().inDuel(owner)&&enabled(center.getWorld())&&loaded(center)
            &&plugin.getConfig().getBoolean("terrain.abilities.spiritbomb",true);
    }
    public void spiritImpact(Player owner,Location center,double power){
        if(!craterAllowed(owner,center)||budget<=0||craters.size()>=4)return;
        var c=plugin.getConfig();
        int limit=SpiritBombMath.blockLimit(power,c.getInt("terrain.spirit-bomb-max-blocks",240));
        int radius=Math.min(Math.max(0,Math.min(8,c.getInt("terrain.spirit-bomb-radius",8))),(int)Math.ceil(SpiritBombMath.radius(power)));
        if(limit<=0||radius<=0)return;
        Block hit=center.getBlock();Set<String> allowed=new HashSet<>(c.getStringList("terrain.materials"));
        Location arenaA=c.getLocation("adventure.arena-a"),arenaB=c.getLocation("adventure.arena-b");
        if(!eligible(hit,allowed,arenaA,arenaB))return;
        BlockData data=hit.getBlockData();budget--;
        if(!remove(owner,hit,data))return;
        emitDebris(center,data,new TerrainGeometry.Offset(0,0,0),power);
        if(limit>1)craters.add(new Crater(owner,center,power,radius,limit-1));
    }
    private void tickCraters(){
        if(craters.isEmpty())return;
        var c=plugin.getConfig();Set<String> allowed=new HashSet<>(c.getStringList("terrain.materials"));
        Location arenaA=c.getLocation("adventure.arena-a"),arenaB=c.getLocation("adventure.arena-b");
        int scan=128;
        int jobs=craters.size();
        while(jobs-->0&&scan>0&&budget>0){
            Crater job=craters.removeFirst();
            Player owner=Bukkit.getPlayer(job.owner);
            if(!craterAllowed(owner,job.center))continue;
            World w=job.center.getWorld();int slice=8;
            while(job.remaining>0&&job.offsets.hasNext()&&scan>0&&budget>0&&slice>0){
                var o=job.offsets.next();scan--;
                if(o.x()==0&&o.y()==0&&o.z()==0)continue;
                int x=job.center.getBlockX()+o.x(),y=job.center.getBlockY()+o.y(),z=job.center.getBlockZ()+o.z();
                if(y<w.getMinHeight()||y>=w.getMaxHeight()||!w.isChunkLoaded(x>>4,z>>4))continue;
                Block block=w.getBlockAt(x,y,z);
                if(!eligible(block,allowed,arenaA,arenaB))continue;
                job.remaining--;budget--;slice--;BlockData data=block.getBlockData();
                if(remove(owner,block,data))emitDebris(block.getLocation(),data,o,job.power);
            }
            if(job.remaining>0&&job.offsets.hasNext())craters.addLast(job);
        }
    }
    private void emitDebris(Location base,BlockData data,TerrainGeometry.Offset offset,double power){
        var c=plugin.getConfig();
        if(!c.getBoolean("terrain.debris",true)||debrisBudget<=0||debris.size()>=Math.max(0,Math.min(32,c.getInt("terrain.debris-max",24)))||!loaded(base))return;
        if(base.getWorld().getPlayers().stream().noneMatch(p->p.getLocation().distanceSquared(base)<1024))return;
        debrisBudget--;
        Location origin=base.clone().add(.2,.15,.2);
        double speed=Math.min(.32,.08+Math.sqrt(power)*.015);
        Vector velocity=new Vector(offset.x(),0,offset.z());
        if(velocity.lengthSquared()==0)velocity=new Vector(Math.random()-.5,0,Math.random()-.5);
        if(velocity.lengthSquared()>1e-8)velocity.normalize().multiply(speed);
        velocity.setY(.28+Math.min(.3,Math.sqrt(power)*.035));
        BlockDisplay display=base.getWorld().spawn(origin,BlockDisplay.class,e->{
            e.setBlock(data);e.setPersistent(false);e.setGravity(false);e.setInvulnerable(true);
            e.setTeleportDuration(2);e.setViewRange(.6f);
            e.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(.6f),new Quaternionf()));
        });
        debris.add(new Debris(display,origin,velocity,tick));
    }
    public void shutdown(){debris.forEach(d->d.display.remove());debris.clear();craters.clear();}
}
