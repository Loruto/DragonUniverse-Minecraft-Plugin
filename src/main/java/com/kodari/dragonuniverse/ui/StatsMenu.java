package com.kodari.dragonuniverse.ui;
import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import java.util.*;
public final class StatsMenu implements Listener {
 private final DragonUniversePlugin plugin;
 private static final int[] SLOTS={10,11,12,13,14,15,16};
 private static final Material[] ICONS={Material.IRON_SWORD,Material.GOLDEN_APPLE,Material.FEATHER,Material.BLAZE_POWDER,Material.AMETHYST_SHARD,Material.LAPIS_LAZULI,Material.SHIELD};
 private static final class Holder implements InventoryHolder {Inventory inventory;final UUID owner;Holder(UUID owner){this.owner=owner;}public Inventory getInventory(){return inventory;}}
 public StatsMenu(DragonUniversePlugin plugin){this.plugin=plugin;}
 private ItemStack item(Material material,String name,List<String> lines){var i=new ItemStack(material);var meta=i.getItemMeta();meta.displayName(Component.text(name,NamedTextColor.GOLD));meta.lore(lines.stream().map(s->(Component)Component.text(s,NamedTextColor.GRAY)).toList());i.setItemMeta(meta);return i;}
 public void open(Player player){var holder=new Holder(player.getUniqueId());holder.inventory=Bukkit.createInventory(holder,27,Component.text("DragonUniverse | Attributes"));render(holder.inventory,plugin.profile(player));holder.inventory.setItem(22,item(Material.ARROW,"Back to warrior menu",List.of()));player.openInventory(holder.inventory);}
 private void render(Inventory inv,Profile p){inv.setItem(4,item(Material.NETHER_STAR,"Level "+p.level(),List.of("XP: "+Stats.xpIntoLevel(p.xp)+" / "+Stats.xpForNext(p.xp),"Available points: "+p.points,"Base power: "+(int)p.power())));var all=Profile.Stat.values();for(int k=0;k<all.length;k++){var stat=all[k];inv.setItem(SLOTS[k],item(ICONS[k],stat.name().replace('_',' ')+" | "+p.stat(stat)+"/100",List.of(Stats.benefit(p,stat),"Left-click: +1 | Shift-left: +5","Diminishing returns after 25 and 60")));}}
 @EventHandler public void click(InventoryClickEvent e){if(!(e.getView().getTopInventory().getHolder() instanceof Holder h))return;e.setCancelled(true);if(!(e.getWhoClicked() instanceof Player p)||!h.owner.equals(p.getUniqueId())||!e.isLeftClick()||p.isDead())return;if(e.getRawSlot()==22){Bukkit.getScheduler().runTask(plugin,()->{if(p.isOnline()&&p.getOpenInventory().getTopInventory().getHolder()==h)plugin.openMenu(p,false);});return;}for(int k=0;k<SLOTS.length;k++)if(e.getRawSlot()==SLOTS[k]){plugin.spendStat(p,Profile.Stat.values()[k],e.isShiftClick()?5:1);render(h.inventory,plugin.profile(p));return;}}
 @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Holder)e.setCancelled(true);}
}
