package com.kodari.dragonuniverse.ui;

import com.kodari.dragonuniverse.DragonUniversePlugin;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class ProtectedItemsTest {
    private ProtectedItems policy() {
        DragonUniversePlugin plugin = mock(DragonUniversePlugin.class);
        when(plugin.getName()).thenReturn("DragonUniverse");
        return new ProtectedItems(plugin);
    }
    private ItemStack item() {
        ItemStack stack = mock(ItemStack.class);
        ItemMeta meta = mock(ItemMeta.class);
        when(stack.hasItemMeta()).thenReturn(true);
        when(stack.getItemMeta()).thenReturn(meta);
        when(meta.getPersistentDataContainer()).thenReturn(mock(PersistentDataContainer.class));
        return stack;
    }
    private <P,C> ItemStack tagged(String key, PersistentDataType<P,C> type) {
        ItemStack stack = item();
        when(stack.getItemMeta().getPersistentDataContainer()
                .has(new NamespacedKey("dragonuniverse",key),type)).thenReturn(true);
        return stack;
    }
    @Test public void allSixCustomCategoriesAreProtected() {
        var policy = policy();
        assertTrue(policy.protectedItem(tagged("warrior_guide",PersistentDataType.BYTE)));
        assertTrue(policy.protectedItem(tagged("technique_focus",PersistentDataType.STRING)));
        assertTrue(policy.protectedItem(tagged("rpg_gear",PersistentDataType.STRING)));
        assertTrue(policy.protectedItem(tagged("scouter",PersistentDataType.BYTE)));
        assertTrue(policy.protectedItem(tagged("potara",PersistentDataType.BYTE)));
        assertTrue(policy.protectedItem(tagged("dragon_ball",PersistentDataType.INTEGER)));
        assertFalse(policy.protectedItem(item()));
        assertFalse(policy.protectedItem(null));
    }
    @Test public void deathMovesExactStacksRatherThanCopying() {
        var policy = policy();
        ItemStack normal = item();
        ItemStack focus = tagged("technique_focus",PersistentDataType.STRING);
        ItemStack ball = tagged("dragon_ball",PersistentDataType.INTEGER);
        var drops = new ArrayList<>(List.of(normal,focus,ball));
        var keep = new ArrayList<ItemStack>();
        policy.retain(drops,keep);
        assertEquals(List.of(normal),drops);
        assertEquals(List.of(focus,ball),keep);
        policy.retain(drops,keep);
        assertEquals(2,keep.size());
    }
    @Test public void keepInventoryDoesNotDuplicate() {
        var policy = policy();
        PlayerDeathEvent event = mock(PlayerDeathEvent.class);
        when(event.getKeepInventory()).thenReturn(true);
        policy.death(event);
        verify(event,never()).getDrops();
        verify(event,never()).getItemsToKeep();
    }
    @Test public void tutorialPagesRemainShortAndCoverOnboarding() {
        assertTrue(WarriorGuide.CHAPTERS.size() >= 15);
        for (var c : WarriorGuide.CHAPTERS) {
            assertFalse(c.heading().isBlank());
            assertTrue(c.heading().length()+c.body().length() < 300);
        }
        assertTrue(WarriorGuide.CHAPTERS.stream().anyMatch(c->c.body().contains("/createcharacter")));
        assertTrue(WarriorGuide.CHAPTERS.stream().anyMatch(c->c.body().contains("/tutorial")));
    }
}
