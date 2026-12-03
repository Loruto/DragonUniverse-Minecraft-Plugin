package com.kodari.dragonuniverse.combat;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.form.Forms;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.*;

/** Main-thread bounded simulation; visual entities do not drive collision or damage. */
public final class Abilities {
    private record Spec(String id,double damage,double range,int cooldown,int charge,double speed,boolean beam,Color color) {}
    private record Charge(Spec spec,long start,UUID world,boolean held,int slot) {}
    private static final class Shot {
        final UUID owner; final Spec spec; final World world; final Vector direction;
        Vector position; final Vector visualOrigin; double remaining,power; int age; ItemDisplay visual; Transformation lastTransform; final Set<UUID> viewers=new HashSet<>();
        Shot(Player p,Spec s,double power){owner=p.getUniqueId();spec=s;world=p.getWorld();position=p.getEyeLocation().toVector();direction=p.getEyeLocation().getDirection().normalize();visualOrigin=position.clone();remaining=s.range;this.power=power;}
    }
    private record Step(Shot shot,Vector delta,RayTraceResult hit,boolean unloaded) {}
    private final DragonUniversePlugin plugin;
    private final TerrainDamage terrain;
    private final CombatVisuals effects;
    private final GroundSlams slams;
    private final Map<UUID,Map<String,Long>> cooldowns=new HashMap<>();
    private final Map<UUID,Charge> charges=new HashMap<>();
    private final List<Shot> shots=new ArrayList<>();
    private long tick;
    private final Map<UUID,Long> barriers=new HashMap<>();
    public boolean barrier(UUID id){return barriers.getOrDefault(id,0L)>tick;}
    private static final class Struggle {
        final Shot a,b; final Location center; final long end; final double initialA,initialB; long nextA,nextB;
        Struggle(Shot a,Shot b,Location center,long end){this.a=a;this.b=b;this.center=center;this.end=end;initialA=a.power;initialB=b.power;}
    }
    private final Map<UUID,Struggle> struggles=new HashMap<>();
    private boolean valid(Player p,Shot s){return p!=null&&p.isOnline()&&!p.isDead()&&p.getWorld()==s.world&&p.getGameMode()==GameMode.SURVIVAL&&!plugin.fusions().legs(p);}
    public void boost(Player p){UUID id=p.getUniqueId();Struggle c=struggles.get(id);if(c==null){p.sendMessage("No active beam struggle.");return;}boolean a=c.a.owner.equals(id);Shot shot=a?c.a:c.b;Profile d=plugin.profile(p);if(!valid(p,shot)||tick>=(c.end)||tick<(a?c.nextA:c.nextB)||!d.hasKi(8)){p.sendMessage("Boost requires 8 Ki and a half-second cooldown.");return;}d.spendKi(8);if(a)c.nextA=tick+10;else c.nextB=tick+10;shot.power+=com.kodari.dragonuniverse.rpg.RpgRules.clashBoost(a?c.initialA:c.initialB);}
    private void end(Struggle c){struggles.remove(c.a.owner,c);struggles.remove(c.b.owner,c);removeVisual(c.a);removeVisual(c.b);}
    private void tickStruggles(){for(Struggle c:new HashSet<>(struggles.values())){Player a=Bukkit.getPlayer(c.a.owner),b=Bukkit.getPlayer(c.b.owner);if(!valid(a,c.a)||!valid(b,c.b)||!plugin.adventures().canInteractCombat(c.a.owner,c.b.owner)||!loaded(c.center)||a.getLocation().distanceSquared(c.center)>4096||b.getLocation().distanceSquared(c.center)>4096){end(c);continue;}render(c.a,c.center.toVector());render(c.b,c.center.toVector());if(tick%5==0){dust(c.center.getWorld(),c.center,Color.WHITE,2,12,.3);}if(tick<c.end)continue;end(c);boolean tie=CombatMath.tied(c.a.power,c.b.power);if(tie){a.sendMessage("Beam struggle: stalemate!");b.sendMessage("Beam struggle: stalemate!");continue;}Shot win=c.a.power>c.b.power?c.a:c.b,lose=win==c.a?c.b:c.a;Player winner=win==c.a?a:b,loser=win==c.a?b:a;winner.sendMessage("Beam struggle won!");loser.sendMessage("Beam struggle lost!");win.power=CombatMath.clashRemainder(win.power,lose.power);win.position=c.center.toVector();win.remaining=Math.max(0,win.remaining-win.spec.speed);if(win.remaining>0&&shots.size()<Math.max(8,Math.min(128,plugin.getConfig().getInt("combat.max-shots",64))))shots.add(win);}}

    public Abilities(DragonUniversePlugin plugin){this.plugin=plugin;this.terrain=new TerrainDamage(plugin);this.effects=new CombatVisuals(plugin);this.slams=new GroundSlams(plugin,terrain,effects);}
    private Spec spec(String id){
        var c=plugin.getConfig().getConfigurationSection("abilities."+id); if(c==null)return null;
        boolean beam=Set.of("kamehameha","galickgun","finalflash","specialbeamcannon","deathbeam","masenko","dodonray","godbreaker").contains(id);
        int charge=switch(id){case "kiblast","deathbeam","dodonray"->0;case "spiritbomb"->60;case "finalflash"->40;default->24;};
        String hex=c.getString("color",switch(id){case "galickgun","specialbeamcannon"->"AD60FF";case "finalflash","destructodisc","masenko"->"FFD84D";case "deathbeam"->"FF5095";case "kiblast"->"FF9C36";case "bigbangattack"->"55EADB";default->"55B8FF";});
        Color color;try{color=Color.fromRGB(Integer.parseInt(hex.replace("#",""),16));}catch(RuntimeException e){color=Color.fromRGB(0x55B8FF);}
        return new Spec(id,clamp(c.getDouble("damage"),1,100),clamp(c.getDouble("range"),1,64),(int)clamp(c.getInt("cooldown"),1,300),(int)clamp(c.getInt("charge-ticks",charge),0,100),clamp(c.getDouble("speed",beam?2.5:1.2),.3,4),c.getBoolean("beam",beam),color);
    }
    private static double clamp(double n,double min,double max){return Double.isFinite(n)?Math.max(min,Math.min(max,n)):min;}
    private double cost(Profile p,Spec s,double factor){return Math.max(5,s.damage*1.5*Stats.kiEfficiency(p))*RacialTraits.kiCost(p)*RacialSkills.kiCost(p,System.currentTimeMillis())*(1+(factor-1)*.5);}
    private boolean ready(UUID id,Spec s){return cooldowns.getOrDefault(id,Map.of()).getOrDefault(s.id,0L)<=tick;}
    public boolean charging(UUID id){return charges.containsKey(id);}
    public void cancelCharge(UUID id){charges.remove(id);effects.clearCharge(id);}
    public boolean isChargeable(String id){var s=spec(id);return s!=null&&s.charge>0&&!id.equals("healing")&&!id.equals("energybarrier");}
    public boolean beginHeld(Player player,String id){
        UUID owner=player.getUniqueId();if(charges.containsKey(owner)||!isChargeable(id))return false;
        activate(player,id,true);Charge c=charges.get(owner);return c!=null&&c.held;
    }
    public void releaseHeld(Player player,String id,int ticks){
        UUID owner=player.getUniqueId();Charge c=charges.get(owner);
        if(c==null||!c.held||!c.spec.id.equals(id))return;
        cancelCharge(owner);
        if(!player.isOnline()||player.isDead()||player.getGameMode()==GameMode.SPECTATOR||plugin.lives().eliminated(player)||plugin.fusions().legs(player)||player.getInventory().getHeldItemSlot()!=c.slot||!plugin.holdsTechnique(player,id))return;
        if(player.getWorld().getUID().equals(c.world)&&ticks>=1)launch(player,c.spec,CombatMath.chargeMultiplier((int)Math.min(ticks,tick-c.start),c.spec.charge));
    }
    public void activate(Player player,String id){activate(player,id,false);}
    private void activate(Player player,String id,boolean held){
        var p=plugin.profile(player);var s=spec(id);UUID owner=player.getUniqueId();if(s==null||p.race==null||player.isDead()||player.getGameMode()==GameMode.SPECTATOR)return;
        if(struggles.containsKey(owner)){player.sendMessage("Use /clash to boost your current beam.");return;}
        if(!TechniqueProgression.unlocked(p,id)){player.sendMessage(TechniqueProgression.requirements(p,id));return;}
        if(id.equals("energybarrier")||id.equals("healing")){
            if(charges.containsKey(owner)||!ready(owner,s)||!p.hasKi(cost(p,s,1))||plugin.adventures().inDuel(player)&&id.equals("healing")||plugin.fusions().active(player)&&id.equals("healing")){player.sendMessage("Technique unavailable: cooldown, charge, Ki or combat mode.");return;}
            p.spendKi(cost(p,s,1));cooldowns.computeIfAbsent(owner,k->new HashMap<>()).put(id,tick+s.cooldown*20L);
            if(id.equals("energybarrier")){barriers.put(owner,tick+80);player.sendMessage("Energy barrier: 4 seconds of reduced incoming combat damage.");}else{player.setHealth(Math.min(player.getMaxHealth(),player.getHealth()+6));player.sendMessage("Healing: restored up to 6 HP.");}dust(player.getWorld(),player.getLocation().add(0,1,0),s.color,1.5f,18,.5);return;
        }
        var current=charges.get(owner);
        if(current!=null){if(held||current.held)return;if(!current.spec.id.equals(id)){player.sendMessage("Cancel your current charge first: /cancelcharge");return;}cancelCharge(owner);release(player,current);return;}
        if(!ready(owner,s)||!p.hasKi(cost(p,s,1))){player.sendMessage("Technique cooling down or insufficient Ki.");return;}
        if(s.charge==0){launch(player,s,1);return;}
        charges.put(owner,new Charge(s,tick,player.getWorld().getUID(),held,player.getInventory().getHeldItemSlot()));player.playSound(player.getLocation(),"dragonuniverse:charge",.7f,1);player.sendMessage("Charging "+id+(held?" — release right-click to fire.":" — activate again to release; /cancelcharge to cancel."));
    }
    private void release(Player p,Charge c){if(p.getWorld().getUID().equals(c.world))launch(p,c.spec,CombatMath.chargeMultiplier((int)(tick-c.start),c.spec.charge));}
    private void launch(Player player,Spec s,double factor){
        UUID id=player.getUniqueId();Profile p=plugin.profile(player);double cost=cost(p,s,factor);
        int cap=Math.max(8,Math.min(128,plugin.getConfig().getInt("combat.max-shots",64)));
        if(!TechniqueProgression.unlocked(p,s.id)||!ready(id,s)||!p.hasKi(cost)||shots.size()>=cap||shots.stream().filter(x->x.owner.equals(id)).count()>=3){player.sendMessage("Cannot release: cooldown, Ki or active-shot limit.");return;}
        p.spendKi(cost);cooldowns.computeIfAbsent(id,k->new HashMap<>()).put(s.id,tick+s.cooldown*20L);
        double power=s.damage*Stats.energy(p)*RacialSkills.energy(p,System.currentTimeMillis())*Forms.multiplier(p)*(1+p.techniqueMastery.getOrDefault(s.id,0)*.002)*factor;
        shots.add(new Shot(player,s,power));player.playSound(player.getLocation(),"dragonuniverse:cast",1,1);player.playSound(player.getLocation(),"minecraft:entity.blaze.shoot",.35f,1.5f);
    }
    public String chargeText(UUID id){Struggle struggle=struggles.get(id);if(struggle!=null){double own=struggle.a.owner.equals(id)?struggle.a.power:struggle.b.power;return "CLASH "+Math.round(100*own/(struggle.a.power+struggle.b.power))+"% | /clash";}var c=charges.get(id);return c==null?"":"CHARGE "+Math.min(100,(tick-c.start)*100/c.spec.charge)+"%";}
    private void removeVisual(Shot s){if(s.visual!=null){s.visual.remove();s.visual=null;}s.lastTransform=null;s.viewers.clear();}
    private static final Set<String> STRETCHABLE=Set.of("kamehameha","galickgun","finalflash","specialbeamcannon","deathbeam","masenko","dodonray","godbreaker");
    private void render(Shot s){render(s,s.position);}
    private void render(Shot s,Vector tip){
        if(!plugin.getConfig().getBoolean("visual.energy-models",true)) {removeVisual(s);return;}
        boolean beam=s.spec.beam&&STRETCHABLE.contains(s.spec.id)
            &&plugin.getConfig().getBoolean("visual.continuous-beams",true);
        Location at=tip.toLocation(s.world);
        Transformation transform=null;
        if(beam){
            // The simulation still starts at eye height. Only the displayed origin
            // is lowered toward the casting pose; the tip follows the real ray.
            Vector origin=s.visualOrigin.clone().add(s.direction.clone().multiply(.25)).add(new Vector(0,-.35,0));
            Vector axis=tip.clone().subtract(origin);
            double distance=axis.length();
            if(distance<.05)return;
            axis.multiply(1/distance);
            var shape=BeamGeometry.shape(distance,s.spec.id,s.power);
            at=origin.add(axis.clone().multiply(shape.anchorDistance())).toLocation(s.world);
            // Existing beam models occupy local z=-1.25..0.5. Rotate local +Z
            // directly onto the beam axis, without depending on entity yaw conventions.
            Quaternionf rotation=new Quaternionf().rotationTo(0f,0f,1f,(float)axis.getX(),(float)axis.getY(),(float)axis.getZ());
            transform=new Transformation(new Vector3f(),rotation,new Vector3f((float)shape.width(),(float)shape.width(),(float)shape.lengthScale()),new Quaternionf());
        }else {
            at.setDirection(s.direction);
            if(!s.spec.beam&&plugin.getConfig().getBoolean("visual.projectile-scaling",true)){
                var shape=EnergyVisualMath.projectile(s.spec.id,s.power);
                var spin=new Quaternionf().rotateY(s.spec.id.equals("destructodisc")?s.age*.65f:0f);
                transform=new Transformation(new Vector3f(),new Quaternionf(),new Vector3f((float)shape.x(),(float)shape.y(),(float)shape.z()),spin);
            }
        }
        if(!loaded(at)){removeVisual(s);return;}
        boolean created=s.visual==null||!s.visual.isValid();
        // Re-evaluate only periodically, including when a pack is accepted mid-fight.
        if(created&&tick%4!=0&&s.age>1)return;
        if(created||tick%5==0){
            Set<UUID> next=new HashSet<>();
            Location head=tip.toLocation(s.world),origin=s.visualOrigin.toLocation(s.world);
            Player owner=Bukkit.getPlayer(s.owner);
            for(Player viewer:s.world.getPlayers()){
                if(!plugin.hasPack(viewer)||owner!=null&&!viewer.equals(owner)&&!viewer.canSee(owner))continue;
                Location location=viewer.getLocation();
                if(location.distanceSquared(head)<2304||location.distanceSquared(origin)<2304)next.add(viewer.getUniqueId());
            }
            if(next.isEmpty()){removeVisual(s);return;}
            if(created){
                s.viewers.clear();
                var item=new org.bukkit.inventory.ItemStack(Material.PAPER);
                var meta=item.getItemMeta();meta.setItemModel(new NamespacedKey("dragonuniverse","energy_"+s.spec.id));item.setItemMeta(meta);
                final Transformation initial=transform;
                s.lastTransform=initial;
                s.visual=s.world.spawn(at,ItemDisplay.class,d->{
                    d.setPersistent(false);d.setGravity(false);d.setInvulnerable(true);d.setVisibleByDefault(false);
                    d.setItemStack(item);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                    d.setTeleportDuration(1);d.setInterpolationDuration(1);d.setBrightness(new Display.Brightness(15,15));d.setViewRange(1.0f);
                    if(initial!=null)d.setTransformation(initial);
                });
            }
            for(UUID id:next)if(!s.viewers.contains(id)){Player viewer=Bukkit.getPlayer(id);if(viewer!=null)viewer.showEntity(plugin,s.visual);}
            for(UUID id:s.viewers)if(!next.contains(id)){Player viewer=Bukkit.getPlayer(id);if(viewer!=null)viewer.hideEntity(plugin,s.visual);}
            s.viewers.clear();s.viewers.addAll(next);
        }
        if(!created){
            Location old=s.visual.getLocation();
            if(old.distanceSquared(at)>1e-8||old.getYaw()!=at.getYaw()||old.getPitch()!=at.getPitch())s.visual.teleport(at);
            // Avoid redundant metadata writes for stationary clash beams.
            if(transform!=null&&!sameTransform(transform,s.lastTransform)){
                s.visual.setInterpolationDelay(0);s.visual.setTransformation(transform);s.lastTransform=transform;
            }else if(transform==null&&s.lastTransform!=null){
                s.visual.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(1),new Quaternionf()));s.lastTransform=null;
            }
        }
    }
    private static boolean sameTransform(Transformation a,Transformation b){
        return b!=null&&a.getTranslation().equals(b.getTranslation())&&a.getScale().equals(b.getScale())
            &&a.getLeftRotation().equals(b.getLeftRotation())&&a.getRightRotation().equals(b.getRightRotation());
    }
    public boolean armSlam(Player p){return slams.arm(p);}
    public void cancelSlamArm(UUID id){slams.cancelArm(id);}
    public boolean slamHit(Player p,LivingEntity target){return slams.hit(p,target);}
    public void clearSlams(UUID id){slams.clear(id);}
    public void shutdown(){slams.shutdown();shots.forEach(this::removeVisual);shots.clear();for(Struggle c:new HashSet<>(struggles.values()))end(c);charges.clear();effects.shutdown();terrain.shutdown();}
    public void clear(UUID id){slams.clear(id);effects.clearCharge(id);effects.forgetViewer(id);for(Shot s:shots)s.viewers.remove(id);for(Struggle c:new HashSet<>(struggles.values())){c.a.viewers.remove(id);c.b.viewers.remove(id);}barriers.remove(id);Struggle c=struggles.get(id);if(c!=null)end(c);charges.remove(id);shots.removeIf(s->{if(!s.owner.equals(id))return false;removeVisual(s);return true;});}
    public void tick(){
        tick++;effects.beginTick(tick);if(!barriers.isEmpty())barriers.values().removeIf(until->until<=tick);terrain.resetBudget();slams.tick(tick);if(!struggles.isEmpty())tickStruggles();
        if(tick%200==0){cooldowns.values().forEach(m->m.values().removeIf(t->t<=tick));cooldowns.values().removeIf(Map::isEmpty);}
        if(charges.isEmpty()&&shots.isEmpty())return;
        for(var entry:new ArrayList<>(charges.entrySet())){
            Player p=Bukkit.getPlayer(entry.getKey());Charge c=entry.getValue();
            if(p==null||!p.isOnline()||p.isDead()||!p.getWorld().getUID().equals(c.world)||p.getGameMode()==GameMode.SPECTATOR||plugin.lives().eliminated(p)||plugin.fusions().legs(p)){cancelCharge(entry.getKey());continue;}
            if(c.held){if(p.getInventory().getHeldItemSlot()!=c.slot||!plugin.holdsTechnique(p,c.spec.id)||!p.hasActiveItem()&&tick-c.start>2||tick-c.start>=600){plugin.cancelTechniqueCharge(p);continue;}}else if(tick-c.start>=c.spec.charge+40){cancelCharge(entry.getKey());release(p,c);continue;}
            effects.charge(p,c.spec.id,c.spec.color,EnergyVisualMath.progress(tick-c.start,c.spec.charge));
        }
        if(shots.isEmpty())return;
        var steps=new ArrayList<Step>();
        for(Shot s:shots){
            Player owner=Bukkit.getPlayer(s.owner);if(owner==null||owner.isDead()||owner.getWorld()!=s.world||owner.getGameMode()==GameMode.SPECTATOR||++s.age>240){steps.add(new Step(s,new Vector(),null,true));continue;}
            double travel=Math.min(s.remaining,s.spec.speed);Vector delta=s.direction.clone().multiply(travel);
            Location start=s.position.toLocation(s.world),end=s.position.clone().add(delta).toLocation(s.world);
            if(!loaded(start)||!loaded(end)){steps.add(new Step(s,new Vector(),null,true));continue;}
            RayTraceResult hit=s.world.rayTrace(start,s.direction,travel,FluidCollisionMode.NEVER,true,.3,e->e instanceof LivingEntity&&e!=owner&&(!(e instanceof Player p)||p.getGameMode()!=GameMode.SPECTATOR&&!plugin.fusions().legs(p)&&plugin.adventures().canInteractCombat(s.owner,p.getUniqueId())&&owner.canSee(p))&&(e instanceof Player||!plugin.adventures().inDuel(owner)));
            if(hit!=null)delta=hit.getHitPosition().clone().subtract(s.position);
            steps.add(new Step(s,delta,hit,false));
        }
        Set<Shot> removed=new HashSet<>(),clashed=new HashSet<>();
        for(int i=0;i<steps.size();i++)for(int j=i+1;j<steps.size();j++){
            Step a=steps.get(i),b=steps.get(j);Shot x=a.shot,y=b.shot;
            if(x.owner.equals(y.owner)||a.unloaded||b.unloaded||removed.contains(x)||removed.contains(y)||clashed.contains(x)||clashed.contains(y)||!x.spec.beam||!y.spec.beam||x.world!=y.world||!plugin.adventures().canInteractCombat(x.owner,y.owner)||x.direction.dot(y.direction)>-.2)continue;
            Vector r=x.position.clone().subtract(y.position),v=x.direction.clone().multiply(x.spec.speed).subtract(y.direction.clone().multiply(y.spec.speed));
            double limit=Math.min(a.delta.length()/x.spec.speed,b.delta.length()/y.spec.speed);
            double t=Math.min(limit,CombatMath.closestTime(r.getX(),r.getY(),r.getZ(),v.getX(),v.getY(),v.getZ()));
            if(r.add(v.multiply(t)).lengthSquared()>.85*.85)continue;
            Location center=x.position.clone().add(x.direction.clone().multiply(x.spec.speed*t)).add(y.position.clone().add(y.direction.clone().multiply(y.spec.speed*t))).multiply(.5).toLocation(x.world);
            clashed.add(x);clashed.add(y);removed.add(x);removed.add(y);
            Player px=Bukkit.getPlayer(x.owner),py=Bukkit.getPlayer(y.owner);
            if(valid(px,x)&&valid(py,y)&&!struggles.containsKey(x.owner)&&!struggles.containsKey(y.owner)&&struggles.size()<24){
                x.remaining=Math.max(0,x.remaining-x.position.distance(center.toVector()));y.remaining=Math.max(0,y.remaining-y.position.distance(center.toVector()));
                Struggle c=new Struggle(x,y,center,tick+80);struggles.put(x.owner,c);struggles.put(y.owner,c);cancelCharge(x.owner);cancelCharge(y.owner);
                px.sendMessage("Beam struggle! /clash boosts power for 4 seconds (8 Ki, free for infinite-Ki fighters).");py.sendMessage("Beam struggle! /clash boosts power for 4 seconds (8 Ki, free for infinite-Ki fighters).");
            }
            dust(x.world,center,Color.WHITE,2,18,.5);x.world.spawnParticle(Particle.ELECTRIC_SPARK,center,20,.4,.4,.4,.1);x.world.playSound(center,"dragonuniverse:clash",1,1);

        }
        for(Step step:steps){Shot s=step.shot;if(step.unloaded||removed.contains(s)||!shots.contains(s)){removed.add(s);continue;}
            // A surviving beam proceeds along its original direction, retaining reduced power.
            double distance=step.delta.length();if(tick%Math.max(1,plugin.getConfig().getInt("combat.trail-interval",2))==0)for(double d=0;d<distance;d+=1.0){Location point=s.position.clone().add(s.direction.clone().multiply(d)).toLocation(s.world);dust(s.world,point,s.spec.color,s.spec.beam?1.4f:1.1f,1,0);dust(s.world,point,Color.WHITE,.65f,1,0);}
            s.position.add(step.delta);s.remaining-=distance;render(s);
            if(s.spec.id.equals("spiritbomb")&&(step.hit!=null||s.remaining<.001)){spiritImpact(s,step.hit);removed.add(s);continue;}
            if(step.hit!=null){Location impact=s.position.toLocation(s.world);dust(s.world,impact,s.spec.color,1.5f,10,.35);effects.impact(impact,s.spec.color,s.power,step.hit.getHitBlock()!=null);if(step.hit.getHitEntity() instanceof LivingEntity target){Player owner=Bukkit.getPlayer(s.owner);if(owner!=null&&!owner.isDead())plugin.energyDamage(owner,target,s.spec.id,s.power);}else if(step.hit.getHitBlock()!=null){Player owner=Bukkit.getPlayer(s.owner);if(owner!=null&&!owner.isDead()){boolean cleared=terrain.impact(owner,step.hit.getHitBlock().getLocation(),s.spec.id,s.power,s.spec.beam,s.direction);if(cleared&&s.spec.beam&&s.power>=18&&s.remaining>1){s.power*=.82;s.position.add(s.direction.clone().multiply(.1));s.remaining-=.1;continue;}}}removed.add(s);}
            else if(s.remaining<.001)removed.add(s);
        }
        shots.removeIf(s->{if(!removed.contains(s))return false;Struggle c=struggles.get(s.owner);if(c==null||(c.a!=s&&c.b!=s))removeVisual(s);return true;});
    }
    private void spiritImpact(Shot s,RayTraceResult hit){
        Player owner=Bukkit.getPlayer(s.owner);
        if(owner==null||owner.isDead()||!owner.isOnline()||owner.getWorld()!=s.world||!Double.isFinite(s.power)||s.power<=0)return;
        Location at=s.position.toLocation(s.world);
        if(!loaded(at))return;
        double radius=SpiritBombMath.radius(s.power);
        effects.spiritImpact(owner,at,s.spec.color,radius);
        boolean duel=plugin.adventures().inDuel(owner);
        LivingEntity direct=hit!=null&&hit.getHitEntity() instanceof LivingEntity e?e:null;
        if(direct!=null)plugin.energyDamage(owner,direct,s.spec.id,s.power);
        if(!duel&&!owner.isDead()&&owner.isOnline()&&owner.getWorld()==s.world){
            var targets=s.world.getNearbyEntities(at,radius,radius,radius,e->e instanceof LivingEntity l
                &&l!=owner&&l!=direct&&!l.isDead()&&(!(l instanceof Player q)||q.getGameMode()==GameMode.SURVIVAL
                &&!plugin.fusions().legs(q)&&owner.canSee(q)&&plugin.adventures().canInteractCombat(s.owner,q.getUniqueId())))
                .stream().map(e->(LivingEntity)e)
                .filter(e->e.getLocation().distanceSquared(at)<=radius*radius)
                .sorted(Comparator.comparingDouble(e->e.getLocation().distanceSquared(at))).limit(12).toList();
            for(LivingEntity target:targets){
                if(owner.isDead()||!owner.isOnline()||owner.getWorld()!=s.world)break;
                if(target.isDead()||target.getWorld()!=s.world)continue;
                double damage=s.power*SpiritBombMath.falloff(target.getLocation().distance(at),radius);
                if(damage>0)plugin.energyDamage(owner,target,s.spec.id,damage);
            }
            if(hit!=null&&hit.getHitBlock()!=null)terrain.spiritImpact(owner,hit.getHitBlock().getLocation(),s.power);
        }
    }
    private static boolean loaded(Location l){return l.getWorld().isChunkLoaded(l.getBlockX()>>4,l.getBlockZ()>>4);}
    private static void dust(World w,Location l,Color color,float size,int count,double spread){w.spawnParticle(Particle.DUST,l,count,spread,spread,spread,0,new Particle.DustOptions(color,size));}
}
