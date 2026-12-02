package com.kodari.dragonuniverse.ui;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import java.util.Collection;
import java.util.Iterator;

/** Retain genuine custom items, not ordinary renamed vanilla items. */
public final class ProtectedItems implements Listener {
    private final NamespacedKey guide, focus, gear, scouter, potara;
    private final DragonUniversePlugin plugin;
    public ProtectedItems(DragonUniversePlugin plugin) {
        this.plugin=plugin;
        String namespace = plugin.getName().toLowerCase(java.util.Locale.ROOT);
        guide = new NamespacedKey(namespace, "warrior_guide");
        focus = new NamespacedKey(namespace, "technique_focus");
        gear = new NamespacedKey(namespace, "rpg_gear");
        scouter = new NamespacedKey(namespace, "scouter");
        potara = new NamespacedKey(namespace, "potara");
    }

    /** Only the tutorial and ability focus are non-droppable. */
    boolean blocksManualDrop(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        PersistentDataContainer data = item.getItemMeta().getPersistentDataContainer();
        return data.has(guide, PersistentDataType.BYTE)
            || data.has(focus, PersistentDataType.STRING);
    }

    /** Equipment and consumables are tradable but survive death. Dragon Balls do not. */
    boolean retainsOnDeath(ItemStack item) {
        if (blocksManualDrop(item)) return true;
        if (item == null || !item.hasItemMeta()) return false;
        PersistentDataContainer data = item.getItemMeta().getPersistentDataContainer();
        return data.has(gear, PersistentDataType.STRING)
            || data.has(scouter, PersistentDataType.BYTE)
            || data.has(potara, PersistentDataType.BYTE);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void drop(PlayerDropItemEvent event) {
        if (!blocksManualDrop(event.getItemDrop().getItemStack())) return;
        event.setCancelled(true);
        event.getPlayer().sendMessage("Ability focuses and the Warrior's Guide cannot be dropped.");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void inventoryDrop(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack item = switch (event.getAction()) {
            case DROP_ALL_CURSOR, DROP_ONE_CURSOR -> event.getCursor();
            case DROP_ALL_SLOT, DROP_ONE_SLOT -> event.getCurrentItem();
            default -> null;
        };
        if (blocksManualDrop(item)) {
            event.setCancelled(true);
            player.sendMessage("Ability focuses and the Warrior's Guide cannot be dropped.");
        }
    }

    // Paper retains these exact stacks; remove them from drops to prevent duplication.
    void retain(Collection<ItemStack> drops, Collection<ItemStack> keep) {
        for (Iterator<ItemStack> it = drops.iterator(); it.hasNext();) {
            ItemStack item = it.next();
            if (retainsOnDeath(item)) {
                it.remove();
                keep.add(item);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void death(PlayerDeathEvent event) {
        if(plugin.lives()!=null&&plugin.lives().eliminated(event.getEntity())){event.setKeepInventory(false);event.getDrops().clear();event.getItemsToKeep().clear();return;}
        if (!event.getKeepInventory()) retain(event.getDrops(), event.getItemsToKeep());
    }
}
