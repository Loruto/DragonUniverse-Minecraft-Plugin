package com.kodari.dragonuniverse.visual;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.kodari.dragonuniverse.DragonUniversePlugin;
import com.kodari.dragonuniverse.form.Kaioken;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** All state and profile mutations are confined to the server thread. */
public final class TransformationSkins {
    private record Result(ProfileProperty texture, String error, long expires) {}
    private record Request(String form, String account) {}

    private final DragonUniversePlugin plugin;
    private final Map<String, Result> cache = new HashMap<>();
    private final Set<String> pending = new HashSet<>();
    private final Map<UUID, Request> requests = new HashMap<>();
    private final Map<UUID, String> status = new HashMap<>();
    private final Map<UUID, List<ProfileProperty>> originals = new HashMap<>();

    public TransformationSkins(DragonUniversePlugin plugin) {
        this.plugin = plugin;
    }

    public String status(Player player) {
        return status.getOrDefault(player.getUniqueId(), "BASE");
    }

    public void apply(Player player, String form) {
        UUID id = player.getUniqueId();
        String account = plugin.getConfig().getString("transformation-skins.usernames." + form, "");
        boolean enabled = plugin.getConfig().getBoolean("transformation-skins.enabled", true);
        if (!enabled || account.isBlank()) {
            restore(player);
            status.putIfAbsent(id, enabled ? "NO_MAPPING " + form : "DISABLED");
            return;
        }

        String key = account.toLowerCase(Locale.ROOT);
        Result cached = cache.get(key);
        boolean fresh = cached != null && cached.expires() > System.currentTimeMillis();
        // An uncached lookup must not leave the previous form's skin visible.
        // Cached transitions can replace the texture directly, without a base-skin flash.
        boolean fallbackFailed = false;
        if (!fresh && originals.containsKey(id)) {
            restore(player);
            fallbackFailed = originals.containsKey(id);
        }

        Request request = new Request(form, account);
        requests.put(id, request);
        status.put(id, "LOOKING_UP " + account + (fallbackFailed ? ", RESTORE_FAILED" : ""));
        if (fresh) {
            finish(player, request, cached);
        } else if (pending.add(key)) {
            PlayerProfile lookup = Bukkit.getOnlineMode() ? Bukkit.createProfile(account) : null;
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                Result result = resolve(account, lookup);
                if (plugin.isEnabled()) {
                    Bukkit.getScheduler().runTask(plugin, () -> completeLookup(key, result));
                }
            });
        }
    }

    private static Result resolve(String account, PlayerProfile lookup) {
        try {
            ProfileProperty property;
            if (lookup == null) {
                var skin = MojangSkinLookup.lookup(account);
                property = new ProfileProperty("textures", skin.value(), skin.signature());
            } else {
                lookup.complete(true);
                property = lookup.getProperties().stream()
                        .filter(p -> p.getName().equals("textures") && p.isSigned())
                        .findFirst().orElseThrow(() -> new IOException("Paper returned no signed textures"));
            }
            return new Result(property, "", System.currentTimeMillis() + 3_600_000);
        } catch (IOException | RuntimeException error) {
            return new Result(null, error.getMessage(), System.currentTimeMillis() + 60_000);
        }
    }

    private void completeLookup(String key, Result result) {
        pending.remove(key);
        cache.values().removeIf(entry -> entry.expires() <= System.currentTimeMillis());
        cache.put(key, result);
        if (result.texture() == null) {
            plugin.getLogger().warning("Skin lookup for " + key + " failed: " + result.error());
        }
        // Only current requests are retained, even if a player switches forms repeatedly.
        for (UUID id : new ArrayList<>(requests.keySet())) {
            Request request = requests.get(id);
            if (request != null && key.equalsIgnoreCase(request.account())) {
                Player player = Bukkit.getPlayer(id);
                if (player != null) finish(player, request, result);
            }
        }
    }

    private void finish(Player player, Request request, Result result) {
        UUID id = player.getUniqueId();
        if (!requests.remove(id, request) || !player.isOnline()
                || !request.form().equals(Kaioken.skin(plugin.profile(player)))) return;

        if (result.texture() == null) {
            restore(player);
            status.merge(id, "LOOKUP_FAILED " + request.account() + " (" + result.error() + ")",
                    (restoration, lookup) -> lookup + ", " + restoration);
            player.sendMessage("Transformation active, but its skin is unavailable.");
            return;
        }

        try {
            PlayerProfile profile = player.getPlayerProfile().clone();
            originals.computeIfAbsent(id, ignored -> profile.getProperties().stream()
                    .filter(property -> property.getName().equals("textures")).toList());
            profile.removeProperty("textures");
            profile.setProperty(result.texture());
            String backend="PAPER";
            if(SkinBridge.available()){
                try{SkinBridge.apply(player,result.texture());backend="SKINSRESTORER";}catch(ReflectiveOperationException|RuntimeException ex){plugin.getLogger().warning("SkinsRestorer refresh failed: "+ex);player.setPlayerProfile(profile);backend="PAPER_FALLBACK";}
            }else player.setPlayerProfile(profile);
            status.put(id, backend+" PROFILE_SET " + request.form() + " (" + request.account() + ")");
        } catch (RuntimeException error) {
            restore(player);
            status.merge(id, "APPLY_FAILED " + request.account(), (restoration, apply) -> apply + ", " + restoration);
            plugin.getLogger().warning("Could not apply " + request.form() + " skin: " + error.getMessage());
        }
    }

    public void restore(Player player) {
        UUID id = player.getUniqueId();
        requests.remove(id);
        status.remove(id);
        List<ProfileProperty> original = originals.get(id);
        if (original == null) return;
        try {
            PlayerProfile current = player.getPlayerProfile().clone();
            current.removeProperty("textures");
            original.forEach(current::setProperty);
            boolean restored=false;
            if(SkinBridge.available()&&!original.isEmpty())try{SkinBridge.apply(player,original.getFirst());restored=true;}catch(ReflectiveOperationException|RuntimeException ex){plugin.getLogger().warning("SkinsRestorer base restore failed: "+ex);}
            if(!restored)player.setPlayerProfile(current);
            originals.remove(id);
        } catch (RuntimeException error) {
            status.put(id, "RESTORE_FAILED");
            plugin.getLogger().warning("Could not restore skin for " + player.getName() + ": " + error.getMessage());
        }
    }

    /** Called after the final restoration attempt on quit. */
    public void forget(UUID id) {
        requests.remove(id);
        originals.remove(id);
        status.remove(id);
    }
}
