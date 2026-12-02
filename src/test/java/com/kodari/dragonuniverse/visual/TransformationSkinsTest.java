package com.kodari.dragonuniverse.visual;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.character.Profile;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayDeque;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class TransformationSkinsTest {
    private final UUID id = UUID.randomUUID();
    private final Profile character = new Profile();
    private final DragonUniversePlugin plugin = mock(DragonUniversePlugin.class);
    private final Player player = mock(Player.class);
    private final PlayerProfile working = mock(PlayerProfile.class);
    private final ArrayDeque<Runnable> workers = new ArrayDeque<>();
    private final ArrayDeque<Runnable> completions = new ArrayDeque<>();
    private MockedStatic<Bukkit> bukkit;
    private MockedStatic<MojangSkinLookup> accounts;
    private TransformationSkins skins;

    @Before public void setup() {
        var config = new YamlConfiguration();
        config.set("transformation-skins.usernames.super_saiyan", "Gold");
        config.set("transformation-skins.usernames.super_saiyan_blue", "Blue");
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getLogger()).thenReturn(Logger.getLogger("test"));
        when(plugin.isEnabled()).thenReturn(true);
        when(plugin.profile(player)).thenReturn(character);
        when(player.getUniqueId()).thenReturn(id);
        when(player.isOnline()).thenReturn(true);
        PlayerProfile current = mock(PlayerProfile.class);
        when(player.getPlayerProfile()).thenReturn(current);
        when(current.clone()).thenReturn(working);
        when(working.getProperties()).thenReturn(Set.of(new ProfileProperty("textures", "original", "sig")));

        bukkit = mockStatic(Bukkit.class);
        BukkitScheduler scheduler = mock(BukkitScheduler.class);
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
        bukkit.when(() -> Bukkit.getPlayer(id)).thenReturn(player);
        when(scheduler.runTaskAsynchronously(eq(plugin), any(Runnable.class))).thenAnswer(call -> {
            workers.add(call.getArgument(1)); return null;
        });
        when(scheduler.runTask(eq(plugin), any(Runnable.class))).thenAnswer(call -> {
            completions.add(call.getArgument(1)); return null;
        });
        accounts = mockStatic(MojangSkinLookup.class);
        for (String account : new String[]{"Gold", "Blue"}) {
            accounts.when(() -> MojangSkinLookup.lookup(account))
                    .thenReturn(new MojangSkinLookup.Texture(account, "sig"));
        }
        skins = new TransformationSkins(plugin);
    }

    @After public void close() {
        if (accounts != null) accounts.close();
        if (bukkit != null) bukkit.close();
    }

    private void select(String form) {
        character.form = form;
        skins.apply(player, form);
    }

    @Test public void onlineServerKeepsPaperProfileLookup() {
        PlayerProfile lookup = mock(PlayerProfile.class);
        when(lookup.getProperties()).thenReturn(Set.of(new ProfileProperty("textures", "from-paper", "sig")));
        bukkit.when(Bukkit::getOnlineMode).thenReturn(true);
        bukkit.when(() -> Bukkit.createProfile("Gold")).thenReturn(lookup);
        select("super_saiyan");
        workers.remove().run();
        completions.remove().run();
        verify(lookup).complete(true);
        verify(player).setPlayerProfile(working);
        accounts.verifyNoInteractions();
    }

    @Test public void delayedFirstFormCannotOverrideSecondAndOriginalCanBeRestored() {
        select("super_saiyan");
        select("super_saiyan_blue");
        workers.removeLast().run();
        workers.removeFirst().run();
        verify(player, never()).setPlayerProfile(any());
        completions.removeFirst().run();
        completions.removeFirst().run();
        verify(player, times(1)).setPlayerProfile(working);
        assertEquals("PAPER PROFILE_SET super_saiyan_blue (Blue)", skins.status(player));
        skins.restore(player);
        var properties = org.mockito.ArgumentCaptor.forClass(ProfileProperty.class);
        verify(working, times(2)).setProperty(properties.capture());
        assertEquals("Blue", properties.getAllValues().get(0).getValue());
        assertEquals("original", properties.getAllValues().get(1).getValue());
        assertEquals("BASE", skins.status(player));
    }

    @Test public void uncachedTransitionRestoresOriginalWhileWaiting() {
        select("super_saiyan");
        workers.remove().run();
        completions.remove().run();

        select("super_saiyan_blue");
        assertEquals("LOOKING_UP Blue", skins.status(player));
        assertEquals(1, workers.size());
        var properties = org.mockito.ArgumentCaptor.forClass(ProfileProperty.class);
        verify(working, times(2)).setProperty(properties.capture());
        assertEquals("Gold", properties.getAllValues().get(0).getValue());
        assertEquals("original", properties.getAllValues().get(1).getValue());

        workers.remove().run();
        completions.remove().run();
        assertEquals("PAPER PROFILE_SET super_saiyan_blue (Blue)", skins.status(player));
        verify(player, times(3)).setPlayerProfile(working);
    }

    @Test public void cachedTransitionReplacesTextureWithoutBaseFlash() {
        select("super_saiyan");
        workers.remove().run();
        completions.remove().run();
        select("super_saiyan_blue");
        workers.remove().run();
        completions.remove().run();

        select("super_saiyan");
        assertTrue(workers.isEmpty());
        assertEquals("PAPER PROFILE_SET super_saiyan (Gold)", skins.status(player));
        var properties = org.mockito.ArgumentCaptor.forClass(ProfileProperty.class);
        verify(working, times(4)).setProperty(properties.capture());
        assertEquals("Gold", properties.getAllValues().get(3).getValue());
        skins.restore(player);
        verify(player, times(5)).setPlayerProfile(working);
    }

    @Test public void sharedLookupCannotReapplyAfterPowerDown() {
        select("super_saiyan");
        select("super_saiyan");
        assertEquals(1, workers.size());
        workers.remove().run();
        skins.restore(player);
        completions.remove().run();
        verify(player, never()).setPlayerProfile(any());
        assertEquals("BASE", skins.status(player));
    }

    @Test public void repeatedFailureUsesBackoffAndIsInspectable() throws Exception {
        accounts.when(() -> MojangSkinLookup.lookup("Gold")).thenThrow(new java.io.IOException("HTTP 429"));
        select("super_saiyan");
        workers.remove().run();
        completions.remove().run();
        select("super_saiyan");
        assertTrue(workers.isEmpty());
        assertTrue(skins.status(player).contains("HTTP 429"));
        skins.forget(id);
        assertEquals("BASE", skins.status(player));
    }

    @Test public void temporarySkinBackendAppliesAndRestoresOriginal() throws Exception {
        try(var bridge=mockStatic(SkinBridge.class)){
            bridge.when(SkinBridge::available).thenReturn(true);
            select("super_saiyan");workers.remove().run();completions.remove().run();
            bridge.verify(()->SkinBridge.apply(eq(player),argThat(property->property.getValue().equals("Gold"))));
            assertEquals("SKINSRESTORER PROFILE_SET super_saiyan (Gold)",skins.status(player));
            skins.restore(player);
            bridge.verify(()->SkinBridge.apply(eq(player),argThat(property->property.getValue().equals("original"))));
            verify(player,never()).setPlayerProfile(any());
            assertEquals("BASE",skins.status(player));
        }
    }
    @Test public void failedTemporaryBackendFallsBackToPaper() throws Exception {
        try(var bridge=mockStatic(SkinBridge.class)){
            bridge.when(SkinBridge::available).thenReturn(true);
            bridge.when(()->SkinBridge.apply(eq(player),any(ProfileProperty.class))).thenThrow(new ReflectiveOperationException("test failure"));
            select("super_saiyan");workers.remove().run();completions.remove().run();
            assertEquals("PAPER_FALLBACK PROFILE_SET super_saiyan (Gold)",skins.status(player));
            verify(player).setPlayerProfile(working);
            skins.restore(player);verify(player,times(2)).setPlayerProfile(working);
        }
    }
}
