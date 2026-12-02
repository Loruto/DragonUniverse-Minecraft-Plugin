package com.kodari.dragonuniverse.world;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.form.InstinctRules;
import org.bukkit.NamespacedKey;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.*;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class InstinctThreatsTest {
    @Test public void creeperExplosionAndZombieResolveAsOrdinaryMobs(){
        var plugin=mock(DragonUniversePlugin.class);
        var defender=mock(Player.class);var event=mock(EntityDamageEvent.class);var damage=mock(DamageSource.class);
        when(event.getDamageSource()).thenReturn(damage);
        var creeper=mock(Creeper.class);var zombie=mock(Zombie.class);
        var data=mock(PersistentDataContainer.class);when(creeper.getPersistentDataContainer()).thenReturn(data);when(zombie.getPersistentDataContainer()).thenReturn(data);
        var key=new NamespacedKey("dragonuniverse","boss");
        when(damage.getDirectEntity()).thenReturn(creeper);
        assertSame(creeper,InstinctThreats.source(event));
        assertEquals(0,InstinctThreats.power(plugin,key,InstinctThreats.source(event),defender),0);
        when(damage.getCausingEntity()).thenReturn(zombie);
        assertSame(zombie,InstinctThreats.source(event));
        assertEquals(0,InstinctThreats.power(plugin,key,zombie,defender),0);
    }
    @Test public void playerProjectilesUseShootersPowerAndHazardsHaveNoOpponent(){
        var plugin=mock(DragonUniversePlugin.class);var defender=mock(Player.class);var attacker=mock(Player.class);
        var p=new Profile();p.race=Profile.Race.ANDROID;p.form="android_super";when(plugin.profile(attacker)).thenReturn(p);
        var event=mock(EntityDamageEvent.class);var damage=mock(DamageSource.class);when(event.getDamageSource()).thenReturn(damage);
        var arrow=mock(Arrow.class);when(arrow.getShooter()).thenReturn(attacker);when(damage.getDirectEntity()).thenReturn(arrow);
        assertSame(attacker,InstinctThreats.source(event));
        var key=new NamespacedKey("dragonuniverse","boss");
        assertEquals(InstinctRules.power(p),InstinctThreats.power(plugin,key,attacker,defender),0);
        assertTrue(Double.isNaN(InstinctThreats.power(plugin,key,null,defender)));
        assertTrue(Double.isNaN(InstinctThreats.power(plugin,key,defender,defender)));
    }
}
