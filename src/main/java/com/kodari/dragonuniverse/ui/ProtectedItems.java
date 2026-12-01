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
    private final NamespacedKey guide, focus, gear, scouter, potara, ball;
    public ProtectedItems(DragonUniversePlugin plugin) {
        String namespace = plugin.getName().toLowerCase(java.util.Locale.ROOT);
        guide = new NamespacedKey(namespace, "warrior_guide");
        focus = new NamespacedKey(namespace, "technique_focus");
        gear = new NamespacedKey(namespace, "rpg_gear");
        scouter = new NamespacedKey(namespace, "scouter");
        potara = new NamespacedKey(namespace, "potara");
        ball = new NamespacedKey(namespace, "dragon_ball");
    }

    boolean protectedItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        PersistentDataContainer data = item.getItemMeta().getPersistentDataContainer();
        return data.has(guide, PersistentDataType.BYTE)
            || data.has(focus, PersistentDataType.STRING)
            || data.has(gear, PersistentDataType.STRING)
            || data.has(scouter, PersistentDataType.BYTE)
            || data.has(potara, PersistentDataType.BYTE)
            || data.has(ball, PersistentDataType.INTEGER);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void drop(PlayerDropItemEvent event) {
        if (!protectedItem(event.getItemDrop().getItemStack())) return;
        event.setCancelled(true);
        event.getPlayer().sendMessage("DragonUniverse items cannot be dropped.");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void inventoryDrop(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack item = switch (event.getAction()) {
            case DROP_ALL_CURSOR, DROP_ONE_CURSOR -> event.getCursor();
            case DROP_ALL_SLOT, DROP_ONE_SLOT -> event.getCurrentItem();
            default -> null;
        };
        if (protectedItem(item)) {
            event.setCancelled(true);
            player.sendMessage("DragonUniverse items cannot be dropped.");
        }
    }

    // Paper retains these exact stacks; remove them from drops to prevent duplication.
    void retain(Collection<ItemStack> drops, Collection<ItemStack> keep) {
        for (Iterator<ItemStack> it = drops.iterator(); it.hasNext();) {
            ItemStack item = it.next();
            if (protectedItem(item)) {
                it.remove();
                keep.add(item);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void death(PlayerDeathEvent event) {
        if (!event.getKeepInventory()) retain(event.getDrops(), event.getItemsToKeep());
    }
}
