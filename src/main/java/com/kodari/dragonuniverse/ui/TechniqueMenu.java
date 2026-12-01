package com.kodari.dragonuniverse.ui;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.combat.TechniqueProgression;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;
import java.util.*;

public final class TechniqueMenu implements Listener {
    public static final List<String> IDS=List.of("kamehameha","galickgun","kiblast","finalflash","specialbeamcannon","destructodisc","deathbeam","bigbangattack","masenko","spiritbomb","dodonray","burningattack","hellzonegrenade","godbreaker","energybarrier","healing");
    public static final List<String> NAMES=List.of("Kamehameha","Galick Gun","Ki Blast","Final Flash","Special Beam Cannon","Destructo Disc","Death Beam","Big Bang Attack","Masenko","Spirit Bomb","Dodon Ray","Burning Attack","Hellzone Grenade","God Breaker","Energy Barrier","Healing");
    private final DragonUniversePlugin plugin;
    private final NamespacedKey focusKey;
    public TechniqueMenu(DragonUniversePlugin plugin) { this.plugin=plugin; focusKey=new NamespacedKey(plugin,"technique_focus"); }
    private static final class Holder implements InventoryHolder {
        private Inventory inventory;
        private final UUID owner;
        Holder(UUID owner){this.owner=owner;}
        @Override public Inventory getInventory(){return inventory;}
    }
    public void open(Player player, Profile p) {
        var holder=new Holder(player.getUniqueId()); holder.inventory=Bukkit.createInventory(holder,36,Component.text("DragonUniverse • Techniques"));
        for(int i=0;i<IDS.size();i++) {
            String id=IDS.get(i); boolean known=TechniqueProgression.unlocked(p,id);
            var item=playerHasModel(player,known)?icon(id):new ItemStack(known?Material.FIRE_CHARGE:Material.GRAY_DYE);
            var meta=item.getItemMeta();
            meta.displayName(Component.text(NAMES.get(i),known?net.kyori.adventure.text.format.NamedTextColor.GOLD:net.kyori.adventure.text.format.NamedTextColor.GRAY));
            meta.lore(List.of(Component.text(id.equals(p.selectedTechnique)&&known?"Selected":known?"Unlocked":"Locked"),
                net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize("Mastery: "+ProgressionView.bar(p.techniqueMastery.getOrDefault(id,0),100)),
                Component.text(known?"Click to equip":TechniqueProgression.requirements(p,id)))); item.setItemMeta(meta);
            holder.inventory.setItem(9+i,item);
        }
        var back=new ItemStack(Material.ARROW);var bm=back.getItemMeta();bm.displayName(Component.text("Back to warrior menu"));back.setItemMeta(bm);holder.inventory.setItem(31,back);player.openInventory(holder.inventory);
    }
    private boolean playerHasModel(Player player,boolean known){return known&&plugin.hasPack(player);}
    private ItemStack icon(String id) {
        int i=IDS.indexOf(id); if(i<0) throw new IllegalArgumentException("Unknown technique");
        var item=new ItemStack(Material.PAPER); var meta=item.getItemMeta(); meta.displayName(Component.text(NAMES.get(i))); meta.setItemModel(new NamespacedKey(plugin,id)); item.setItemMeta(meta); return item;
    }
    private ItemStack focus(String id){var item=icon(id);var meta=item.getItemMeta();meta.getPersistentDataContainer().set(focusKey,PersistentDataType.STRING,id);meta.lore(List.of(Component.text("Right-click to charge / release (instant for quick attacks)")));item.setItemMeta(meta);return item;}
    @EventHandler public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof Holder h))return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!h.owner.equals(p.getUniqueId())||!e.isLeftClick()||e.isShiftClick()||p.isDead())return;
        int raw=e.getRawSlot();
        if(raw!=31&&(raw<9||raw>=9+IDS.size()))return;
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline()||p.isDead()||p.getOpenInventory().getTopInventory().getHolder()!=h||plugin.fusions().legs(p))return;
            if(raw==31){if(plugin.fusions().active(p))p.closeInventory();else plugin.openMenu(p,false);return;}
            int i=raw-9;String id=IDS.get(i);var profile=plugin.profile(p);
            if(!TechniqueProgression.unlocked(profile,id)){p.sendMessage(TechniqueProgression.requirements(profile,id));return;}
            var inv=p.getInventory(); int existing=-1;
            for(int slot=0;slot<36;slot++){var item=inv.getItem(slot);if(item!=null&&item.hasItemMeta()&&item.getItemMeta().getPersistentDataContainer().has(focusKey,PersistentDataType.STRING)){existing=slot;break;}}
            if(existing>=0)inv.setItem(existing,focus(id));else if(!inv.addItem(focus(id)).isEmpty()){p.sendMessage("Free an inventory slot first.");return;}
            profile.selectedTechnique=id;plugin.saveProfile(p);p.closeInventory();p.sendMessage("Equipped "+NAMES.get(i));
        });
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Holder)e.setCancelled(true);}
    @EventHandler public void use(PlayerInteractEvent e){
        if(e.getHand()!=EquipmentSlot.HAND||(e.getAction()!=Action.RIGHT_CLICK_AIR&&e.getAction()!=Action.RIGHT_CLICK_BLOCK))return;
        var item=e.getItem();if(item==null||!item.hasItemMeta())return;
        String id=item.getItemMeta().getPersistentDataContainer().get(focusKey,PersistentDataType.STRING);if(id==null||!IDS.contains(id))return;
        e.setCancelled(true);if(!id.equals(plugin.profile(e.getPlayer()).selectedTechnique)){e.getPlayer().sendMessage("Equip this technique with /techniques first.");return;}plugin.cast(e.getPlayer(),id);
    }
}
