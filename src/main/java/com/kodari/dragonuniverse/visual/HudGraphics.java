package com.kodari.dragonuniverse.visual;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
public final class HudGraphics {
 private static final Key FONT=Key.key("dragonuniverse:hud");
 private HudGraphics(){}
 public static Component bar(int start,double value,double maximum){return Component.text(String.valueOf((char)(start+bucket(value,maximum))),NamedTextColor.WHITE).font(FONT);}
 public static int bucket(double value,double maximum){if(!Double.isFinite(value)||!Double.isFinite(maximum)||maximum<=0)return 0;return (int)Math.round(10*Math.max(0,Math.min(1,value/maximum)));}
}
