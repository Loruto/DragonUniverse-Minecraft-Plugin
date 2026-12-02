package com.kodari.dragonuniverse.visual;

import com.destroystokyo.paper.profile.ProfileProperty;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.lang.reflect.Method;

/** Optional SkinsRestorer 15.x integration. No persistent skin selection writes. */
final class SkinBridge {
    private SkinBridge(){}
    static boolean available(){var manager=Bukkit.getPluginManager();return manager!=null&&manager.isPluginEnabled("SkinsRestorer");}
    static void apply(Player player,ProfileProperty texture)throws ReflectiveOperationException{
        var sr=Bukkit.getPluginManager().getPlugin("SkinsRestorer");
        if(sr==null||!sr.isEnabled())throw new IllegalStateException("SkinsRestorer unavailable");
        var loader=sr.getClass().getClassLoader();
        Class<?> provider=Class.forName("net.skinsrestorer.api.SkinsRestorerProvider",true,loader);
        Class<?> apiClass=Class.forName("net.skinsrestorer.api.SkinsRestorer",true,loader);
        Class<?> property=Class.forName("net.skinsrestorer.api.property.SkinProperty",true,loader);
        Class<?> applier=Class.forName("net.skinsrestorer.api.property.SkinApplier",true,loader);
        Object api=provider.getMethod("get").invoke(null);
        Object instance=apiClass.getMethod("getSkinApplier",Class.class).invoke(api,Player.class);
        Object value=property.getMethod("of",String.class,String.class).invoke(null,texture.getValue(),texture.getSignature());
        Method method=applier.getMethod("applySkin",Object.class,property);
        method.invoke(instance,player,value);
    }
}
