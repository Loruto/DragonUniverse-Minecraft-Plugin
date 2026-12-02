package com.kodari.dragonuniverse.ui;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.Profile;
import com.kodari.dragonuniverse.combat.TechniqueProgression;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import io.papermc.paper.event.player.PlayerStopUsingItemEvent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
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
            meta.lore(List.of(Component.text(known?(equipped(player,id)?"Equipped — click to remove":"Unlocked — click to equip"):"Locked"),
                net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().deserialize("Mastery: "+ProgressionView.bar(p.techniqueMastery.getOrDefault(id,0),100)),
                Component.text(known?"Each ability has its own hotbar item":TechniqueProgression.requirements(p,id)))); item.setItemMeta(meta);
            holder.inventory.setItem(9+i,item);
        }
        var back=new ItemStack(Material.ARROW);var bm=back.getItemMeta();bm.displayName(Component.text("Back to warrior menu"));back.setItemMeta(bm);holder.inventory.setItem(31,back);player.openInventory(holder.inventory);
    }
    private boolean playerHasModel(Player player,boolean known){return known&&plugin.hasPack(player);}
    private ItemStack icon(String id) {
        int i=IDS.indexOf(id); if(i<0) throw new IllegalArgumentException("Unknown technique");
        var item=new ItemStack(Material.PAPER); var meta=item.getItemMeta(); meta.displayName(Component.text(NAMES.get(i))); meta.setItemModel(new NamespacedKey(plugin,id)); item.setItemMeta(meta); return item;
    }
    private String focusId(ItemStack item){return item==null||!item.hasItemMeta()?null:item.getItemMeta().getPersistentDataContainer().get(focusKey,PersistentDataType.STRING);}
    public boolean holds(Player p,String id){return id.equals(focusId(p.getInventory().getItemInMainHand()));}
    public boolean activeFocus(Player p){return p.hasActiveItem()&&focusId(p.getActiveItem())!=null;}
    private boolean equipped(Player p,String id){for(ItemStack item:p.getInventory().getContents())if(id.equals(focusId(item)))return true;return false;}
    private ItemStack focus(String id){var item=icon(id);var meta=item.getItemMeta();meta.getPersistentDataContainer().set(focusKey,PersistentDataType.STRING,id);meta.lore(List.of(Component.text(plugin.isChargeable(id)?"Hold right-click to charge; release to fire":"Right-click to cast")));meta.setMaxStackSize(1);item.setItemMeta(meta);if(plugin.isChargeable(id))item.setData(DataComponentTypes.CONSUMABLE,Consumable.consumable().consumeSeconds(120).animation(ItemUseAnimation.BOW).hasConsumeParticles(false).build());return item;}
    public void upgrade(Player p){var inv=p.getInventory();for(int i=0;i<inv.getSize();i++){String id=focusId(inv.getItem(i));if(id!=null&&IDS.contains(id)){var next=focus(id);if(!next.equals(inv.getItem(i)))inv.setItem(i,next);}}}
    @EventHandler public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof Holder h))return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!h.owner.equals(p.getUniqueId())||!e.isLeftClick()||e.isShiftClick()||p.isDead())return;
        int raw=e.getRawSlot();
        if(raw!=31&&(raw<9||raw>=9+IDS.size()))return;
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline()||p.isDead()||plugin.lives().eliminated(p)||p.getOpenInventory().getTopInventory().getHolder()!=h||plugin.fusions().legs(p))return;
            if(raw==31){if(plugin.fusions().active(p))p.closeInventory();else plugin.openMenu(p,false);return;}
            int i=raw-9;String id=IDS.get(i);var profile=plugin.profile(p);
            if(!TechniqueProgression.unlocked(profile,id)){p.sendMessage(TechniqueProgression.requirements(profile,id));return;}
            var inv=p.getInventory();boolean found=false;
            for(int slot=0;slot<inv.getSize();slot++)if(id.equals(focusId(inv.getItem(slot)))){inv.setItem(slot,null);found=true;}
            if(found){plugin.cancelTechniqueCharge(p);p.sendMessage("Unequipped "+NAMES.get(i));}
            else {int empty=-1;for(int slot=0;slot<9;slot++){var item=inv.getItem(slot);if(item==null||item.getType().isAir()){empty=slot;break;}}if(empty<0){p.sendMessage("Free a hotbar slot first.");return;}inv.setItem(empty,focus(id));profile.selectedTechnique=id;plugin.saveProfile(p);p.sendMessage("Equipped "+NAMES.get(i));}
            open(p,profile);
        });
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Holder)e.setCancelled(true);}
    @EventHandler public void use(PlayerInteractEvent e){
        if(e.getAction()!=Action.RIGHT_CLICK_AIR&&e.getAction()!=Action.RIGHT_CLICK_BLOCK)return;
        var item=e.getItem();if(item==null||!item.hasItemMeta())return;
        String id=item.getItemMeta().getPersistentDataContainer().get(focusKey,PersistentDataType.STRING);if(id==null||!IDS.contains(id))return;
        Player p=e.getPlayer();e.setUseInteractedBlock(Event.Result.DENY);e.setUseItemInHand(Event.Result.DENY);
        if(e.getHand()!=EquipmentSlot.HAND)return;
        if(!TechniqueProgression.unlocked(plugin.profile(p),id)||plugin.lives().eliminated(p)||plugin.fusions().legs(p))return;
        if(!plugin.isChargeable(id)){plugin.cast(p,id);return;}
        if(!item.hasData(DataComponentTypes.CONSUMABLE)){p.getInventory().setItemInMainHand(focus(id));p.sendMessage("Ability upgraded. Hold right-click again.");return;}
        if(p.hasActiveItem()&&id.equals(focusId(p.getActiveItem()))){e.setUseItemInHand(Event.Result.ALLOW);return;}
        if(plugin.beginTechniqueCharge(p,id)){e.setUseItemInHand(Event.Result.ALLOW);p.startUsingItem(EquipmentSlot.HAND);}
    }
    @EventHandler public void release(PlayerStopUsingItemEvent e){String id=focusId(e.getItem());if(id!=null&&holds(e.getPlayer(),id))plugin.releaseTechniqueCharge(e.getPlayer(),id,e.getTicksHeldFor());}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void switchSlot(PlayerItemHeldEvent e){plugin.cancelTechniqueCharge(e.getPlayer());}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void swap(PlayerSwapHandItemsEvent e){plugin.cancelTechniqueCharge(e.getPlayer());}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void openOther(InventoryOpenEvent e){if(e.getPlayer() instanceof Player p)plugin.cancelTechniqueCharge(p);}
    @EventHandler public void consume(PlayerItemConsumeEvent e){if(focusId(e.getItem())!=null){e.setCancelled(true);plugin.cancelTechniqueCharge(e.getPlayer());}
    }
}
