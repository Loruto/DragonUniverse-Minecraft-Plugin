package com.kodari.dragonuniverse;

import com.kodari.dragonuniverse.character.*;
import com.kodari.dragonuniverse.fusion.Fusions;
import com.kodari.dragonuniverse.world.Adventures;
import com.kodari.dragonuniverse.data.ProfileStore;
import com.kodari.dragonuniverse.combat.Abilities;
import com.kodari.dragonuniverse.combat.TechniqueProgression;
import com.kodari.dragonuniverse.admin.AdminCommands;
import com.kodari.dragonuniverse.visual.Auras;
import com.kodari.dragonuniverse.visual.HostedPackRequest;
import com.kodari.dragonuniverse.visual.TransformationSkins;
import com.kodari.dragonuniverse.ui.StatsMenu;
import com.kodari.dragonuniverse.form.Forms;
import com.kodari.dragonuniverse.form.Kaioken;
import com.kodari.dragonuniverse.ui.TechniqueMenu;
import com.kodari.dragonuniverse.dragonball.DragonBalls;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.entity.*;
import org.bukkit.plugin.java.JavaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import java.util.*;
import java.io.*;

public final class DragonUniversePlugin extends JavaPlugin implements Listener {
    private ProfileStore store;
    private LifeSystem lives;
    private com.kodari.dragonuniverse.visual.PdWarning pdWarning;
    public void refreshPdWarning(boolean effect){if(pdWarning!=null)pdWarning.sync(effect);}
    public LifeSystem lives(){return lives;}
    private com.kodari.dragonuniverse.rpg.RpgContent rpg;
    private Fusions fusions;
    private Adventures adventures;
    private TechniqueMenu menu;
    private com.kodari.dragonuniverse.ui.WarriorGuide guide;
    private DragonBalls balls;
    private Abilities abilities;
    private Auras auras;
    private com.kodari.dragonuniverse.visual.ModelDisplays models;
    private long hudFrame;
    private final ArrayDeque<UUID> saveQueue=new ArrayDeque<>();
    private int saveSeconds;
    private void periodicSave(){
        if(++saveSeconds>=60){saveSeconds=0;var queued=new HashSet<>(saveQueue);for(UUID id:store.ids())if(queued.add(id))saveQueue.addLast(id);}
        int count=Math.max(1,Math.min(16,getConfig().getInt("performance.saves-per-second",2)));
        while(count-->0&&!saveQueue.isEmpty())save(saveQueue.removeFirst());
    }
    private TransformationSkins skins;
    private StatAttributes attributes;
    private StatsMenu statsMenu;
    private com.kodari.dragonuniverse.ui.WarriorMenu warriorMenu;
    public void openMenu(Player player,boolean admin){warriorMenu.open(player,admin?"admin":"main");}
    private final Map<UUID,Long> trainingHit=new HashMap<>(), instinctHit=new HashMap<>();
    private final Map<UUID, HostedPackRequest> packRequests = new HashMap<>();
    private final Set<UUID> charging=new HashSet<>(), flying=new HashSet<>();
    private final Map<UUID,Long> dash=new HashMap<>(), guardStart=new HashMap<>(), vanish=new HashMap<>(), lastAttack=new HashMap<>();
    private final Map<UUID,Integer> combo=new HashMap<>();
    private final Map<UUID,String> casting=new HashMap<>();
    @Override public void onEnable(){
        saveDefaultConfig();
        // One-time migration: new requested defaults; retain explicit per-ability settings.
        if(!getConfig().isSet("migration.beta10")){
            getConfig().set("terrain.enabled",true);getConfig().set("terrain.all-worlds",true);
            getConfig().set("terrain.abilities.kiblast",true);getConfig().set("terrain.abilities.deathbeam",true);
            getConfig().set("terrain.max-per-impact",24);getConfig().set("combat.max-shots",24);getConfig().set("migration.beta10",true);saveConfig();
        }
        if(!getConfig().isSet("migration.beta17-ape-skin")){
            if(getConfig().getString("transformation-skins.usernames.great_ape","").isBlank())getConfig().set("transformation-skins.usernames.great_ape","Loruto1989");
            getConfig().set("migration.beta17-ape-skin",true);saveConfig();
        }
        store=new ProfileStore(getDataFolder());menu=new TechniqueMenu(this);balls=new DragonBalls(this);abilities=new Abilities(this);auras=new Auras(this);skins=new TransformationSkins(this);attributes=new StatAttributes(this);statsMenu=new StatsMenu(this);
        var admin=new AdminCommands(this);Objects.requireNonNull(getCommand("duadmin")).setExecutor(admin);Objects.requireNonNull(getCommand("duadmin")).setTabCompleter(admin);
        fusions=new Fusions(this);adventures=new Adventures(this);models=new com.kodari.dragonuniverse.visual.ModelDisplays(this);fusions.recipe();adventures.recipe();rpg=new com.kodari.dragonuniverse.rpg.RpgContent(this);rpg.recipes();
        Objects.requireNonNull(getCommand("fusion")).setExecutor(fusions);Objects.requireNonNull(getCommand("fusion")).setTabCompleter(fusions);
        lives=new LifeSystem(this,store);
        pdWarning=new com.kodari.dragonuniverse.visual.PdWarning(this);
        var pm=getServer().getPluginManager();pm.registerEvents(lives,this);pm.registerEvents(pdWarning,this);pm.registerEvents(fusions,this);pm.registerEvents(adventures,this);pm.registerEvents(rpg,this);getServer().getScheduler().runTaskTimer(this,rpg::tick,20,20);
        getServer().getScheduler().runTaskTimer(this,fusions::tick,1,1);getServer().getScheduler().runTaskTimer(this,adventures::tick,20,20);pm.registerEvents(this,this);pm.registerEvents(menu,this);pm.registerEvents(balls,this);pm.registerEvents(statsMenu,this);warriorMenu=new com.kodari.dragonuniverse.ui.WarriorMenu(this);pm.registerEvents(warriorMenu,this);
        guide=new com.kodari.dragonuniverse.ui.WarriorGuide(this);
        pm.registerEvents(new com.kodari.dragonuniverse.ui.ProtectedItems(this),this);
        for (Player player : Bukkit.getOnlinePlayers()) {
            attributes.apply(player, profile(player));
            offerPack(player);
            rpg.clearGravityPressure(player);lives.reconcile(player);menu.upgrade(player);ensureSurname(player);if(!lives.eliminated(player))guide.ensure(player);
        }
        refreshPdWarning(false);
        getServer().getScheduler().runTaskTimer(this,this::tick,20,20);
        getServer().getScheduler().runTaskTimer(this,abilities::tick,1,1);
        getServer().getScheduler().runTaskTimer(this,auras::tick,1,1);
        getServer().getScheduler().runTaskTimer(this,this::hud,10,10);
        getServer().getScheduler().runTaskTimer(this,models::tick,4,4);
        getServer().getScheduler().runTaskTimer(this,this::periodicSave,20,20);
    }
    private static final String MENU_PACK_SHA1 = "3ffc02ead724877e8272ea9ecba6ba3eb9a5626a";
    private static final String ADVANCED_PACK_SHA1 = "ee970d187a228a3d8b0fb2fdab86760eadf00af9";
    public boolean hasAdvancedCosmeticPack(Player player) {
        HostedPackRequest request=packRequests.get(player.getUniqueId());
        return getConfig().getBoolean("visual.advanced-cosmetics-manual",false)
            ||(request!=null&&request.loadedHash(ADVANCED_PACK_SHA1));
    }
    /** Both the Beta 13 archive and its additive successor support menu artwork. */
    public boolean hasMenuPack(Player player) {
        HostedPackRequest request = packRequests.get(player.getUniqueId());
        return hasAdvancedCosmeticPack(player) || getConfig().getBoolean("visual.menu-icons-manual", false)
            || (request != null && request.loadedHash(MENU_PACK_SHA1));
    }

    public boolean hasPack(Player player) {
        HostedPackRequest request = packRequests.get(player.getUniqueId());
        return hasAdvancedCosmeticPack(player) || (request != null && request.loaded()) || getConfig().getBoolean("resource-pack.manual-installed", false);
    }

    public String packStatusDescription(Player player) {
        HostedPackRequest request = packRequests.get(player.getUniqueId());
        String status = request == null ? "NOT_REQUESTED" : request.status();
        return status + (getConfig().getBoolean("resource-pack.manual-installed", false) ? " (manual override enabled)" : "");
    }

    private void offerPack(Player player) {
        String url = getConfig().getString("resource-pack.url", "");
        String sha = getConfig().getString("resource-pack.sha1", "");
        if (url.isBlank()) return;
        if (!url.startsWith("https://") || !sha.matches("[a-fA-F0-9]{40}")) {
            getLogger().warning("Resource pack needs an HTTPS URL and 40-character SHA-1.");
            return;
        }
        HostedPackRequest request = new HostedPackRequest(sha);
        packRequests.put(player.getUniqueId(), request);
        player.addResourcePack(request.id(), url, HexFormat.of().parseHex(sha), null, false);
    }
    public String transformationDiagnostics(Player player) {
        return "Transformation skin: " + skins.status(player) + " | Cosmetic displays: " + models.describe(player);
    }
    public void shenron(Location loc){models.shenron(loc);}
    public Fusions fusions(){return fusions;}
    public Adventures adventures(){return adventures;}
    public void prepareFusion(Player p){rpg.cancelTraining(p);cancelTechniqueCharge(p);RacialSkills.cancel(profile(p));stopFlight(p);charging.remove(p.getUniqueId());abilities.clear(p.getUniqueId());}
    public void applyMovement(Player p,Profile source){attributes.movement(p,source);}
    public void applyAttributes(Player p){attributes.apply(p,profile(p));}
    public Profile profile(Player p){return store.get(p.getUniqueId());}
    public void saveProfile(Player p){save(p.getUniqueId());}
    private void save(UUID id){try{store.save(id);}catch(IOException e){getLogger().warning("Save failed for "+id+": "+e.getMessage());}}
    @Override public void onDisable(){if(pdWarning!=null)pdWarning.shutdown();if(abilities!=null)abilities.shutdown();if(rpg!=null)rpg.shutdown();if(models!=null)models.shutdown();if(fusions!=null)fusions.shutdown();if(adventures!=null)adventures.shutdown();if(store!=null)store.ids().forEach(this::save);for(Player p:Bukkit.getOnlinePlayers()){stopFlight(p);if(skins!=null)skins.restore(p);if(attributes!=null)attributes.clear(p);
        HostedPackRequest request = packRequests.remove(p.getUniqueId());
        if (request != null) p.removeResourcePack(request.id());
    }}
    private void stopFlight(Player p){if(flying.remove(p.getUniqueId())){if(rpg!=null)rpg.resetFlightSample(p);if(p.getGameMode()!=GameMode.CREATIVE&&p.getGameMode()!=GameMode.SPECTATOR){p.setFlying(false);p.setAllowFlight(false);}}}
    public void base(Player player){var p=profile(player);RacialSkills.cancel(p);p.form="base";p.kaioken=0;p.forcedGreatApe=false;attributes.form(player,p);skins.restore(player);auras.clear(player.getUniqueId());cancelTechniqueCharge(player);}
    public void giveGuide(Player p){guide.ensure(p);}
    public void startGravityTraining(Player p,String[] args){rpg.specialTraining(p,args);}
    public String trainingStatus(Player p){return rpg.trainingStatus(p);}
    public int gravityMaximum(){return rpg.gravityMaximum();}
    public boolean inGravity(Player p){return rpg.inGravity(p);}
    public void resetCharacterSession(Player p){UUID id=p.getUniqueId();rpg.clear(p);adventures.clearCharacter(p);warriorMenu.clear(p);models.clear(p);prepareFusion(p);base(p);dash.remove(id);guardStart.remove(id);vanish.remove(id);lastAttack.remove(id);combo.remove(id);casting.remove(id);trainingHit.remove(id);instinctHit.remove(id);}
    private void ensureSurname(Player p){if(!lives.eliminated(p)&&Surnames.ensure(profile(p),java.util.concurrent.ThreadLocalRandom.current()))saveProfile(p);}
    public void refresh(Player player){var p=profile(player);p.ki=p.infiniteKi()?p.maxKi():Math.min(p.ki,p.maxKi());p.stamina=Math.min(p.stamina,p.maxStamina());attributes.apply(player,p);saveProfile(player);}
    public boolean isCampaignBoss(Entity e){return rpg!=null&&rpg.owner(e)!=null;}
    public Integer ballNumber(org.bukkit.inventory.ItemStack item){return balls.number(item);}
    public boolean armGroundSlam(Player p){return abilities.armSlam(p);}
    public void cancelGroundSlamArm(UUID id){abilities.cancelSlamArm(id);}
    public boolean groundSlamHit(Player p,LivingEntity target){return abilities.slamHit(p,target);}
    public void clearGroundSlams(UUID id){abilities.clearSlams(id);}
    public boolean isKiFlying(Player p){return flying.contains(p.getUniqueId())&&p.isFlying();}
    public boolean isEnergyDamage(Player p){return casting.containsKey(p.getUniqueId());}
    public org.bukkit.inventory.ItemStack dragonBall(int star){return balls.ball(star);}
    public boolean setKaioken(Player player,int tier,boolean force){if(fusions.active(player))return false;
        var p=profile(player);if(tier==0){stopKaioken(player);return true;}
        if(p.race==null||player.isDead()||player.getGameMode()==GameMode.SPECTATOR||Kaioken.tier(tier)==null||!Kaioken.compatible(p.form))return false;
        if(!force&&(!Kaioken.canStart(p,tier)||player.getHealth()<=Math.max(2,player.getMaxHealth()*.15)||p.kaioken==tier))return false;
        rpg.cancelTraining(player);RacialSkills.cancel(p);boolean wasOff=p.kaioken==0;p.kaioken=tier;if(!force)p.spendKi(20);else {p.ki=p.maxKi();p.stamina=p.maxStamina();p.strain=0;}
        charging.remove(player.getUniqueId());cancelTechniqueCharge(player);auras.begin(player,"kaioken x"+tier);if(wasOff&&p.form.equals("base"))skins.apply(player,"kaioken");return true;
    }
    private void stopKaioken(Player player){var p=profile(player);if(p.kaioken==0)return;p.kaioken=0;cancelTechniqueCharge(player);if(p.form.equals("base")){skins.restore(player);auras.clear(player.getUniqueId());}player.sendMessage("Kaioken ended. Body strain: "+p.strain+"%");saveProfile(player);}
    public boolean transform(Player player,String form,boolean force){if(lives.eliminated(player)||fusions.active(player))return false;var p=profile(player);if(form.equals("kaioken"))return setKaioken(player,1,force);if(form.equals("base")){base(player);saveProfile(player);return true;}if(p.race==null||player.isDead()||player.getGameMode()==GameMode.SPECTATOR||!Forms.ALL.containsKey(form))return false;if(!force&&(!Forms.unlock(p,form)||!p.hasKi(20)||p.form.equals(form)))return false;if(form.equals("great_ape")&&!force&&(!apeNight(player)||!apeSpace(player))){player.sendMessage("Great Ape requires an Overworld full-moon night and enough open space.");return false;}if(!Kaioken.compatible(form)&&p.kaioken>0){if(!force){player.sendMessage("Disable Kaioken before entering Ultra Instinct: /kaioken off");return false;}stopKaioken(player);}UUID id=player.getUniqueId();rpg.cancelTraining(player);cancelTechniqueCharge(player);charging.remove(id);if(!force)p.spendKi(20);else p.ki=p.maxKi();RacialSkills.cancel(p);p.form=form;p.forcedGreatApe=force&&form.equals("great_ape");attributes.form(player,p);auras.begin(player,form);skins.apply(player,Kaioken.skin(p));return true;}
    public void spendStat(Player player,Profile.Stat stat,int count){if(fusions.active(player))return;var p=profile(player);if(p.race==null)return;int n=p.spend(stat,count);if(n==0){player.sendMessage("No points or stat capped.");return;}attributes.apply(player,p);saveProfile(player);player.sendMessage("+"+n+" "+stat+" | "+Stats.benefit(p,stat));}
    private boolean apeNight(Player p){World w=p.getWorld();return w.getEnvironment()==World.Environment.NORMAL&&Forms.lunarNight(w.getFullTime(),w.getTime());}
    private boolean apeSpace(Player p){
        if(p.isInsideVehicle()||p.isGliding()||p.isSwimming())return false;
        var box=p.getBoundingBox();double halfX=box.getWidthX()*.9,halfZ=box.getWidthZ()*.9;
        var loc=p.getLocation();World w=loc.getWorld();
        int minX=(int)Math.floor(loc.getX()-halfX),maxX=(int)Math.floor(loc.getX()+halfX);
        int minZ=(int)Math.floor(loc.getZ()-halfZ),maxZ=(int)Math.floor(loc.getZ()+halfZ);
        int minY=(int)Math.floor(box.getMinY()+.01),maxY=(int)Math.floor(box.getMinY()+box.getHeight()*1.8-.01);
        if(minY<w.getMinHeight()||maxY>=w.getMaxHeight()||maxX-minX>8||maxZ-minZ>8||maxY-minY>12)return false;
        for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++){
            if(!w.isChunkLoaded(x>>4,z>>4))return false;
            for(int y=minY;y<=maxY;y++)if(!w.getBlockAt(x,y,z).isPassable())return false;
        }
        return true;
    }
    private void tick(){
        for(Player player:Bukkit.getOnlinePlayers()){
            lives.reconcile(player);if(lives.eliminated(player))continue;
            if(player.isDead()||fusions.legs(player))continue;var p=profile(player);if(p.race==null)continue;UUID id=player.getUniqueId();if(p.infiniteKi())charging.remove(id);
            if(p.form.equals("great_ape")&&!p.forcedGreatApe&&!apeNight(player)){base(player);player.sendMessage("The full-moon power has faded.");}
            var f=Forms.ALL.get(p.form);double drain=(f==null?0:f.drain()*(1-.35*p.mastery.getOrDefault(p.form,0)/100.0)*Stats.kiEfficiency(p))+(flying.contains(id)?3:0)+Kaioken.kiDrain(p);
            double regen=abilities.charging(id)?0:charging.contains(id)?5*Stats.kiRegen(p):Stats.kiRegen(p)*RacialTraits.passiveKi(p);
            p.tickKi(drain,regen);if(p.kaioken==0){p.stamina=Math.min(p.maxStamina(),p.stamina+(player.isSneaking()?.4:1)*Stats.staminaRegen(p)*RacialTraits.staminaRecovery(p)*(p.strain>=30?.5:1));p.strain=Math.max(0,p.strain-2);}
            if(!p.infiniteKi()&&p.ki<=0){if(!p.form.equals("base")||p.kaioken>0)base(player);stopFlight(player);}
            if(p.kaioken>0){double health=Kaioken.healthDrain(p),stamina=Kaioken.staminaDrain(p);p.strain=Math.min(100,p.strain+Kaioken.strainGain(p));p.stamina=Math.max(0,p.stamina-stamina);double floor=Math.max(2,player.getMaxHealth()*.15);if(player.getHealth()>floor)player.setHealth(Math.max(floor,player.getHealth()-health));if(p.strain>=100||p.stamina<=0||player.getHealth()<=floor)stopKaioken(player);}
            if(p.kaioken==0&&p.strain<30&&RacialTraits.regenerates(p)&&p.hasKi(20)&&player.getHealth()<player.getMaxHealth()&&System.currentTimeMillis()-lastAttack.getOrDefault(id,0L)>5000){player.setHealth(Math.min(player.getMaxHealth(),player.getHealth()+RacialTraits.regeneration(p)));p.spendKi(.5);}

        }
    }
    private void hud(){
        hudFrame++;
        for(Player player:Bukkit.getOnlinePlayers()){
            if(player.isDead())continue;if(lives.eliminated(player)){player.sendActionBar(Component.text("PD character data processing",NamedTextColor.RED));continue;}Player body=fusions.body(player);if(body==null)continue;var p=profile(body);if(p.race==null)continue;boolean glyph=hasPack(player)&&getConfig().getBoolean("visual.hud-icons",true);
            String health=glyph?"\uE100":"HP",ki=glyph?"\uE101":"Ki",stamina=glyph?"\uE102":"STA",power=glyph?"\uE103":"PL";
            String charge=abilities.chargeText(body.getUniqueId());if(charge.isEmpty())charge=rpg.trainingStatus(player);if(fusions.active(player))charge=fusions.label(player)+(charge.isEmpty()?"":" | "+charge);
            if(lives.mode()!=LifeRules.Mode.OFF&&hudFrame%16==0&&charge.isEmpty()){player.sendActionBar(Component.text(lives.label(player),NamedTextColor.GOLD));continue;}
            if(glyph&&getConfig().getBoolean("visual.graphical-hud",true)){
                var H=com.kodari.dragonuniverse.visual.HudGraphics.bar(0xE120,body.getHealth(),body.getMaxHealth());
                var K=p.infiniteKi()?Component.text("∞",NamedTextColor.AQUA):com.kodari.dragonuniverse.visual.HudGraphics.bar(0xE130,p.ki,p.maxKi());
                var S=com.kodari.dragonuniverse.visual.HudGraphics.bar(0xE140,p.stamina,p.maxStamina());
                var M=com.kodari.dragonuniverse.visual.HudGraphics.bar(0xE150,p.mastery.getOrDefault(p.kaioken>0?"kaioken":p.form,0),100);
                var strain=com.kodari.dragonuniverse.visual.HudGraphics.bar(0xE160,p.strain,100);
                Component line=Component.text("HP ",NamedTextColor.RED).append(H).append(Component.text(" K ",NamedTextColor.AQUA)).append(K).append(Component.text(" ST ",NamedTextColor.YELLOW)).append(S);
                if(!charge.isEmpty())line=line.append(Component.text("  "+charge));
                else if(hudFrame%16<8)line=line.append(Component.text("  PL "+(long)(p.power()*Forms.multiplier(p)*com.kodari.dragonuniverse.rpg.RpgRules.release(p))+" | "+Kaioken.label(p),NamedTextColor.GOLD));
                else line=line.append(Component.text("  M ")).append(M).append(Component.text("  STR ")).append(strain);
                player.sendActionBar(line);continue;
            }
            player.sendActionBar(hudStat(health," "+(int)Math.ceil(body.getHealth())+"/"+(int)Math.ceil(body.getMaxHealth())+"  ",NamedTextColor.RED,glyph)
                .append(hudStat(ki," "+p.kiLabel()+"  ",NamedTextColor.AQUA,glyph))
                .append(hudStat(stamina," "+(int)p.stamina+"/"+(int)p.maxStamina()+"  ",NamedTextColor.YELLOW,glyph))
                .append(hudStat(power," "+(int)(p.power()*Forms.multiplier(p)*com.kodari.dragonuniverse.rpg.RpgRules.release(p))+"  ",NamedTextColor.GOLD,glyph))
                .append(Component.text(charge.isEmpty()?Kaioken.label(p):charge,NamedTextColor.WHITE)));
        }
    }
    private Component hudStat(String icon,String value,NamedTextColor color,boolean glyph){Component label=Component.text(icon,color);if(glyph)label=label.font(net.kyori.adventure.key.Key.key("dragonuniverse:hud"));return Component.empty().append(label).append(Component.text(value,color));}
    @EventHandler
    public void packStatus(PlayerResourcePackStatusEvent event) {
        HostedPackRequest request = packRequests.get(event.getPlayer().getUniqueId());
        if (request != null) request.acknowledge(event.getID(), event.getStatus().name());
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void racialTeleport(PlayerTeleportEvent e){cancelTechniqueCharge(e.getPlayer());RacialSkills.cancel(profile(e.getPlayer()));}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void racialMode(PlayerGameModeChangeEvent e){cancelTechniqueCharge(e.getPlayer());RacialSkills.cancel(profile(e.getPlayer()));if(profile(e.getPlayer()).form.equals("great_ape"))base(e.getPlayer());}
    @EventHandler public void worldChange(PlayerChangedWorldEvent e){RacialSkills.cancel(profile(e.getPlayer()));if(profile(e.getPlayer()).form.equals("great_ape"))base(e.getPlayer());models.clear(e.getPlayer());models.forgetViewer(e.getPlayer());abilities.clear(e.getPlayer().getUniqueId());auras.clear(e.getPlayer().getUniqueId());}
    @EventHandler public void quit(PlayerQuitEvent e){var p=e.getPlayer();var id=p.getUniqueId();warriorMenu.clear(p);models.clear(p);models.forgetViewer(p);base(p);skins.forget(id);stopFlight(p);charging.remove(id);dash.remove(id);guardStart.remove(id);vanish.remove(id);lastAttack.remove(id);combo.remove(id);casting.remove(id);abilities.clear(id);auras.clear(id);packRequests.remove(id);trainingHit.remove(id);instinctHit.remove(id);try{store.unload(id);}catch(IOException ex){getLogger().warning(ex.getMessage());}}
    @EventHandler public void death(PlayerDeathEvent e){var p=e.getEntity();models.clear(p);base(p);charging.remove(p.getUniqueId());stopFlight(p);combo.remove(p.getUniqueId());abilities.clear(p.getUniqueId());auras.clear(p.getUniqueId());}
    @EventHandler public void sneak(PlayerToggleSneakEvent e){if(e.isSneaking())guardStart.put(e.getPlayer().getUniqueId(),System.currentTimeMillis());else guardStart.remove(e.getPlayer().getUniqueId());}
    @EventHandler public void respawn(PlayerRespawnEvent e){getServer().getScheduler().runTask(this,()->{if(e.getPlayer().isOnline()){lives.reconcile(e.getPlayer());attributes.apply(e.getPlayer(),profile(e.getPlayer()));menu.upgrade(e.getPlayer());if(!lives.eliminated(e.getPlayer()))guide.ensure(e.getPlayer());}});}
    @EventHandler public void join(PlayerJoinEvent e){rpg.clearGravityPressure(e.getPlayer());lives.reconcile(e.getPlayer());attributes.apply(e.getPlayer(),profile(e.getPlayer()));if(profile(e.getPlayer()).race==null || profile(e.getPlayer()).characterName.isBlank())e.getPlayer().sendMessage("§6DragonUniverse §7» §fType /createcharacter to create your character.");offerPack(e.getPlayer());menu.upgrade(e.getPlayer());ensureSurname(e.getPlayer());if(!lives.eliminated(e.getPlayer()))guide.ensure(e.getPlayer());}
    @EventHandler public void kill(EntityDeathEvent e){Player killer=e.getEntity().getKiller();if(isCampaignBoss(e.getEntity())||killer==null||killer.getGameMode()!=GameMode.SURVIVAL||!(e.getEntity() instanceof Monster))return;if(fusions.active(killer)){fusions.reward(killer);return;}var p=profile(killer);if(p.race!=null){int old=p.level();p.reward(25);if(p.level()>old)killer.sendMessage("Level "+p.level()+"! +"+(3*(p.level()-old))+" attribute points.");trainActive(killer,5);}}
    @EventHandler(ignoreCancelled=true,priority=EventPriority.HIGH) public void combat(EntityDamageByEntityEvent e){
        long now=System.currentTimeMillis();
        if(e.getDamager() instanceof Player attacker && e.getCause()==EntityDamageEvent.DamageCause.ENTITY_ATTACK&&!casting.containsKey(attacker.getUniqueId())){
            var p=profile(attacker);UUID id=attacker.getUniqueId();if(p.race!=null){
                int chain=now-lastAttack.getOrDefault(id,0L)<1800?Math.min(3,combo.getOrDefault(id,0)+1):1;
                if(p.stamina>=4){p.stamina-=4;combo.put(id,chain);e.setDamage(e.getDamage()*Stats.melee(p)*Forms.multiplier(p)*RacialTraits.melee(p,attacker.getHealth()/attacker.getMaxHealth())*RacialSkills.melee(p,attacker.getHealth()/attacker.getMaxHealth(),now)*(1+.08*(chain-1)));}else{combo.remove(id);e.setDamage(e.getDamage()*.65);}
                lastAttack.put(id,now);
            }
        }
        if(e.getEntity() instanceof Player defender){var p=profile(defender);if(p.race==null)return;UUID id=defender.getUniqueId();lastAttack.put(id,now);e.setDamage(e.getDamage()*RacialTraits.incoming(p)*Stats.incoming(p)*RacialSkills.incoming(p,now)*Forms.incoming(p)*(abilities.barrier(id)?.65:1));
            var toward=e.getDamager().getLocation().toVector().subtract(defender.getLocation().toVector());
            boolean facing=toward.lengthSquared()>.01&&defender.getLocation().getDirection().dot(toward.normalize())>.15;
            if(!p.form.equals("ultra_instinct")&&defender.isSneaking()&&facing&&p.stamina>=8){p.stamina-=8;boolean perfect=now-guardStart.getOrDefault(id,0L)<=350;e.setDamage(e.getDamage()*(perfect?.15:.55));if(perfect){guardStart.remove(id);if(p.form.equals("base")&&p.kaioken==0&&defender.getGameMode()==GameMode.SURVIVAL&&e.getDamager() instanceof Monster&&e.getDamage()>0&&now-instinctHit.getOrDefault(id,0L)>=3000){instinctHit.put(id,now);train(defender,"instinct",1);}defender.sendMessage("Perfect guard!");defender.playSound(defender.getLocation(),Sound.ITEM_SHIELD_BLOCK,1,1.3f);}}
        }
    }
    private void trainActive(Player player,int amount){var p=profile(player);if((!p.form.equals("base")||p.kaioken==0)&&Forms.pathMatches(p,p.form))train(player,p.form,amount);if(p.kaioken>0)train(player,"kaioken",amount);}
    private void train(Player player,String form,int amount){var p=profile(player);var before=Forms.ALL.keySet().stream().filter(k->Forms.unlock(p,k)).collect(java.util.stream.Collectors.toSet());int oldMastery=p.mastery.getOrDefault(form,0);p.mastery.merge(form,form.equals("instinct")?amount:RacialTraits.mastery(p,amount),(a,b)->Math.min(100,a+b));if(form.equals("super_saiyan_3")&&oldMastery<100&&p.mastery.getOrDefault(form,0)>=100&&p.saiyanPath==Profile.SaiyanPath.NONE)player.sendMessage("Choose your permanent path: /transform choose ssj4 OR /transform choose ssjgod. You cannot unlock both.");if(form.equals("kaioken"))for(int tier:Kaioken.TIERS)if(oldMastery<Kaioken.tier(tier).mastery()&&Kaioken.unlocked(p,tier))player.sendMessage("Kaioken x"+tier+" unlocked: /kaioken "+tier);for(String k:Forms.ALL.keySet())if(!before.contains(k)&&Forms.unlock(p,k))player.sendMessage("Transformation unlocked: /transform "+k);}
    @EventHandler(ignoreCancelled=true,priority=EventPriority.MONITOR) public void hit(EntityDamageByEntityEvent e){if(e.getFinalDamage()<=0||!(e.getDamager() instanceof Player attacker)||!(e.getEntity() instanceof LivingEntity))return;var p=profile(attacker);if(fusions.active(attacker)||p.race==null||attacker.getGameMode()!=GameMode.SURVIVAL||!(e.getEntity() instanceof Monster))return;String technique=casting.get(attacker.getUniqueId());if(technique!=null)p.techniqueMastery.merge(technique,RacialTraits.mastery(p,1),(a,b)->Math.min(100,a+b));long now=System.currentTimeMillis();if(now-trainingHit.getOrDefault(attacker.getUniqueId(),0L)>=3000){trainingHit.put(attacker.getUniqueId(),now);trainActive(attacker,1);}}
    public boolean claimRacialLegacy(Player player,Profile.Race race,int step){
        if(player.isDead()||!player.isOnline()||player.getGameMode()!=GameMode.SURVIVAL||fusions.active(player)||adventures.inDuel(player))return false;
        var p=profile(player);
        if(!RacialLegacies.claim(p,race,step,race!=Profile.Race.NAMEKIAN||adventures.nearMaster(player))){
            player.sendMessage("Legacy requirements not met. Check your race, training, base form and mentor proximity.");return false;
        }
        refresh(player);
        player.sendMessage("§a"+(race==Profile.Race.NAMEKIAN?"Namekian legacy assimilated.":"Boss echo absorbed.")+" "+RacialLegacies.count(p)+"/3.");
        player.getWorld().spawnParticle(Particle.END_ROD,player.getLocation().add(0,1,0),12,.35,.5,.35,.02);
        return true;
    }
    public void useRacialSkill(Player player){
        if(player.isDead()||!player.isOnline()||player.getGameMode()!=GameMode.SURVIVAL||fusions.active(player)||adventures.inDuel(player)){
            player.sendMessage("Racial skills require unfused Survival outside a duel.");return;
        }
        var result=RacialSkills.activate(profile(player),player.getHealth(),player.getMaxHealth(),System.currentTimeMillis());
        player.sendMessage(result.message());
        if(!result.success())return;
        if(result.heal()>0)player.setHealth(Math.min(player.getMaxHealth(),player.getHealth()+result.heal()));
        saveProfile(player);
        player.getWorld().spawnParticle(Particle.END_ROD,player.getLocation().add(0,1,0),12,.35,.5,.35,.02);
    }
    public boolean isChargeable(String id){return abilities.isChargeable(id);}
    public boolean holdsTechnique(Player p,String id){return menu.holds(p,id);}
    public boolean beginTechniqueCharge(Player player,String id){if(lives.eliminated(player)||fusions.legs(player))return false;charging.remove(player.getUniqueId());return abilities.beginHeld(player,id);}
    public void releaseTechniqueCharge(Player player,String id,int ticks){abilities.releaseHeld(player,id,ticks);}
    public void cancelTechniqueCharge(Player p){abilities.cancelCharge(p.getUniqueId());if(menu.activeFocus(p))p.clearActiveItem();}
    public void cast(Player player,String a){if(lives.eliminated(player))return;if(fusions.legs(player))return;if(!TechniqueMenu.IDS.contains(a)){player.sendMessage("Use /techniques to select a technique.");return;}charging.remove(player.getUniqueId());abilities.activate(player,a);}
    public void energyDamage(Player attacker,LivingEntity target,String technique,double power){
        UUID id=attacker.getUniqueId();casting.put(id,technique);try{target.damage(power,attacker);}finally{casting.remove(id);}
    }
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){
        if(!(sender instanceof Player player)){sender.sendMessage("Players only.");return true;}UUID id=player.getUniqueId();var p=profile(player);String cmd=command.getName(),a=args.length==0?"":args[0].toLowerCase(Locale.ROOT);
        if(cmd.equals("pd")||cmd.equals("lives")){player.sendMessage(lives.label(player));return true;}
        if(!lives.allowed(player,cmd)){player.sendMessage("Character data is being processed.");return true;}
        if(cmd.equals("racial")){if(a.equals("skill"))useRacialSkill(player);else if(a.equals("legacy"))warriorMenu.open(player,"racial_legacy");else warriorMenu.open(player,"racial");return true;}
        if(cmd.equals("tutorial")){guide.open(player);return true;}
        if(cmd.equals("createcharacter")){warriorMenu.open(player,"character");return true;}
        if(cmd.equals("name")){warriorMenu.name(player,String.join(" ",args));return true;}
        if(cmd.equals("du")){warriorMenu.open(player,p.race==null||p.characterName.isBlank()?"character":"main");return true;}
        if(cmd.equals("progression")){warriorMenu.open(player,"progression");return true;}
        if(cmd.equals("transform")&&args.length==0){warriorMenu.open(player,"forms");return true;}
        if(cmd.equals("mastery")&&args.length==0){warriorMenu.open(player,"mastery");return true;}
        if(rpg.command(player,cmd,args))return true;
        if(cmd.equals("race")){if(p.race!=null){player.sendMessage("Your race is "+p.race);return true;}try{p.race=Profile.Race.valueOf(a.toUpperCase(Locale.ROOT));attributes.apply(player,p);save(id);player.sendMessage("Race selected: "+p.race+". Create your named character and traits with /character create "+p.race.name().toLowerCase(Locale.ROOT)+" <name>");}catch(IllegalArgumentException ex){player.sendMessage("/race <saiyan|human|namekian|majin|android|frieza>");}return true;}
        if(cmd.equals("dragonball")){balls.command(player,args);return true;}if(p.race==null){player.sendMessage("Type /createcharacter to create your character.");return true;}
        switch(cmd){
            case "training","scouter","boss","tournament","planet" -> adventures.command(player,cmd,args);
            case "stats" -> {if(args.length==0){statsMenu.open(player);break;}if(args.length>=2&&a.equals("add")){try{int count=args.length==3?Integer.parseInt(args[2]):1;if(count<1||count>100||args.length>3)throw new IllegalArgumentException();spendStat(player,Profile.Stat.valueOf(args[1].toUpperCase(Locale.ROOT)),count);}catch(IllegalArgumentException ex){player.sendMessage("/stats add <attribute> [1-100]");}}else player.sendMessage("Level "+p.level()+" | Stats: "+p.stats+" | Points: "+p.points+" | XP: "+p.xp);}
            case "ki" -> {if(p.infiniteKi()){charging.remove(id);player.sendMessage("Ki: ∞ | Androids do not need to charge.");break;}if(a.equals("charge")){if(!charging.add(id))charging.remove(id);}player.sendMessage("Ki: "+p.kiLabel()+" | Charging: "+charging.contains(id));}
            case "kaioken" -> {if(a.isBlank()||a.equals("list")){player.sendMessage(Kaioken.label(p)+" | Kaioken mastery "+p.mastery.getOrDefault("kaioken",0)+"%");for(int tier:Kaioken.TIERS)player.sendMessage("x"+tier+": "+(Kaioken.unlocked(p,tier)?"Unlocked":"Requires Kaioken unlock and "+Kaioken.tier(tier).mastery()+"% Kaioken mastery"));break;}if(a.equals("off")){stopKaioken(player);break;}try{int tier=Integer.parseInt(a.startsWith("x")?a.substring(1):a);if(!setKaioken(player,tier,false))player.sendMessage("Kaioken unavailable: check mastery, Ki, stamina, health, strain and Ultra Instinct compatibility.");}catch(NumberFormatException ex){player.sendMessage("/kaioken <1|2|3|10|20|off|list>");}}
            case "transform" -> {if(a.equals("choose")){if(args.length!=2){player.sendMessage("/transform choose <ssj4|ssjgod> (permanent choice)");break;}String choice=Forms.normalize(args[1]);if(Forms.choose(p,choice)){saveProfile(player);player.sendMessage("Permanent "+p.saiyanPath+" path chosen. Activate: /transform "+choice);}else player.sendMessage("Cannot choose: requires Saiyan race, 100% SSJ3 mastery and no existing choice.");break;}String form=Forms.normalize(a);if(a.isBlank()||a.equals("list")){Forms.ALL.keySet().stream().sorted().forEach(k->player.sendMessage(k+": "+Forms.requirements(p,k)));break;}if(!transform(player,form,false))player.sendMessage(Forms.requirements(p,form)+" (activation requires 20 Ki; cannot activate an already active form)");}
            case "progression" -> {player.sendMessage("Level "+p.level()+" | XP "+Stats.xpIntoLevel(p.xp)+"/"+Stats.xpForNext(p.xp)+" | Points "+p.points);player.sendMessage("Saiyan path: "+p.saiyanPath+". At 100% SSJ3 mastery choose /transform choose ssj4 OR /transform choose ssjgod (permanent). Fight hostile mobs for form and Kaioken mastery. Perfect guard against hostile mobs in unboosted base form to train instinct. Use /kaioken list, /transform list and /techniques.");TechniqueProgression.ALL.keySet().stream().sorted().forEach(k->player.sendMessage(k+": "+TechniqueProgression.requirements(p,k)));}
            case "mastery" -> player.sendMessage("Forms: "+p.mastery+" | Techniques: "+p.techniqueMastery);
            case "ability" -> cast(player,a);
            case "clash" -> abilities.boost(player);
            case "cancelcharge" -> {cancelTechniqueCharge(player);player.sendMessage("Charge cancelled.");}
            case "techniques" -> menu.open(player,p);
            case "dash" -> {long now=System.currentTimeMillis();if(p.stamina>=12&&dash.getOrDefault(id,0L)<=now){p.stamina-=12;dash.put(id,now+4000);player.setVelocity(player.getLocation().getDirection().multiply(Stats.dashSpeed(p)));}}
            case "vanish" -> {long now=System.currentTimeMillis();if(p.stamina<25||vanish.getOrDefault(id,0L)>now){player.sendMessage("Vanish needs 25 stamina and a 6s cooldown.");break;}var dir=player.getLocation().getDirection();dir.setY(0);if(dir.lengthSquared()<.01)break;dir.normalize();var dest=player.getLocation().clone();boolean safe=true;for(int step=0;step<6;step++){dest.add(dir.clone().multiply(.5));if(!dest.getBlock().isPassable()||!dest.clone().add(0,1,0).getBlock().isPassable()||!player.getWorld().getWorldBorder().isInside(dest)){safe=false;break;}}if(!safe){player.sendMessage("Vanish path is obstructed.");break;}var from=player.getLocation();if(player.teleport(dest)){p.stamina-=25;vanish.put(id,now+6000);player.getWorld().spawnParticle(Particle.CLOUD,from.add(0,1,0),15,.3,.5,.3,.02);}}
            case "kifly" -> {if(player.getGameMode()==GameMode.CREATIVE||player.getGameMode()==GameMode.SPECTATOR)break;if(flying.contains(id))stopFlight(player);else if(p.hasKi(6)){rpg.cancelGravity(player);rpg.resetFlightSample(player);flying.add(id);player.setAllowFlight(true);player.setFlying(true);}}
        }return true;
    }
}
