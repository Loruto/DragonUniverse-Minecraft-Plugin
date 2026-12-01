package com.kodari.dragonuniverse.visual;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Resolves only configured cosmetic usernames. Call from an I/O worker. */
final class MojangSkinLookup {
    record Texture(String value, String signature) {}

    interface JsonSource {
        JsonObject read(URI uri) throws IOException;
    }

    private static final int MAX_BYTES = 64 * 1024;

    static Texture lookup(String username) throws IOException {
        return lookup(username, MojangSkinLookup::fetch);
    }

    static Texture lookup(String username, JsonSource source) throws IOException {
        if (!username.matches("[a-zA-Z0-9_]{3,16}")) {
            throw new IOException("invalid skin username");
        }
        try {
            JsonObject account = source.read(URI.create(
                    "https://api.minecraftservices.com/minecraft/profile/lookup/name/" + username));
            String id = account.get("id").getAsString();
            if (!id.matches("[0-9a-fA-F]{32}") || !username.equalsIgnoreCase(account.get("name").getAsString())) {
                throw new IOException("unexpected account in lookup response");
            }

            JsonObject profile = source.read(URI.create(
                    "https://sessionserver.mojang.com/session/minecraft/profile/" + id + "?unsigned=false"));
            if (!id.equalsIgnoreCase(profile.get("id").getAsString())) {
                throw new IOException("unexpected account in session response");
            }
            JsonArray properties = profile.getAsJsonArray("properties");
            for (var entry : properties) {
                JsonObject property = entry.getAsJsonObject();
                if (!"textures".equals(property.get("name").getAsString()) || !property.has("signature")) continue;
                String value = property.get("value").getAsString();
                String signature = property.get("signature").getAsString();
                if (signature.isBlank()) continue;
                String payload = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
                JsonObject signed = JsonParser.parseString(payload).getAsJsonObject();
                if (!id.equalsIgnoreCase(signed.get("profileId").getAsString())) {
                    throw new IOException("unexpected account in texture property");
                }
                JsonObject textures = signed.getAsJsonObject("textures");
                if (textures != null && textures.has("SKIN")) {
                    String url = textures.getAsJsonObject("SKIN").get("url").getAsString();
                    if (!url.isBlank()) return new Texture(value, signature);
                }
            }
            throw new IOException("account has no signed skin texture");
        } catch (RuntimeException malformed) {
            throw new IOException("malformed profile response", malformed);
        }
    }

    private static JsonObject fetch(URI uri) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(4000);
        connection.setReadTimeout(5000);
        try {
            int code = connection.getResponseCode();
            if (code != 200) throw new IOException(uri.getHost() + " HTTP " + code);
            try (var stream = connection.getInputStream()) {
                byte[] body = stream.readNBytes(MAX_BYTES + 1);
                if (body.length > MAX_BYTES) throw new IOException("oversized profile response");
                return JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject();
            }
        } finally {
            connection.disconnect();
        }
    }
}
