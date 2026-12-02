package com.kodari.dragonuniverse.world;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.form.InstinctRules;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.event.entity.*;
import org.bukkit.persistence.PersistentDataType;

/** Attribute a hit to its actual attacker, not the projectile used to deliver it. */
final class InstinctThreats {
    private InstinctThreats(){}
    static Entity source(EntityDamageEvent event){
        Entity source=event.getDamageSource().getCausingEntity();
        if(source==null)source=event.getDamageSource().getDirectEntity();
        if(source==null&&event instanceof EntityDamageByEntityEvent hit)source=hit.getDamager();
        if(source instanceof Projectile projectile&&projectile.getShooter() instanceof Entity shooter)return shooter;
        if(source instanceof TNTPrimed tnt&&tnt.getSource()!=null)return tnt.getSource();
        return source;
    }
    /** NaN means environmental or self-inflicted damage, not an opponent's attack. */
    static double power(DragonUniversePlugin plugin,NamespacedKey boss,Entity source,Player defender){
        if(source==null||source.equals(defender))return Double.NaN;
        if(source instanceof Player attacker){
            var profile=plugin.profile(attacker);
            return profile.race==null?100:InstinctRules.power(profile);
        }
        if(!(source instanceof LivingEntity living))return Double.NaN;
        if(living instanceof Boss||living.getPersistentDataContainer().has(boss,PersistentDataType.BYTE)||plugin.isCampaignBoss(living)){
            var attack=living.getAttribute(Attribute.ATTACK_DAMAGE);
            return InstinctRules.bossPower(living.getMaxHealth(),attack==null?0:attack.getValue());
        }
        return 0;
    }
}
