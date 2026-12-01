package com.kodari.dragonuniverse.visual;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import static org.junit.Assert.*;

public class MojangSkinLookupTest {
    private static final String ID = "0123456789abcdef0123456789abcdef";
    private static final String USER = "TestAccount";
    private final List<String> calls = new ArrayList<>();
    private final JsonObject account = json("{'id':'" + ID + "','name':'testaccount'}");
    private final JsonObject profile = json("{'id':'" + ID + "','properties':[]}");

    private static JsonObject json(String value) {
        return JsonParser.parseString(value.replace('\'', '"')).getAsJsonObject();
    }

    private JsonObject property(String propertyOwner, String textures) {
        var payload = json("{'profileId':'" + propertyOwner + "','textures':" + textures + "}");
        var property = new JsonObject();
        property.addProperty("name", "textures");
        property.addProperty("value", Base64.getEncoder().encodeToString(payload.toString().getBytes(StandardCharsets.UTF_8)));
        property.addProperty("signature", "fixture-signature");
        profile.getAsJsonArray("properties").add(property);
        return property;
    }

    private MojangSkinLookup.Texture lookup(String name) throws IOException {
        return MojangSkinLookup.lookup(name, uri -> {
            calls.add(uri.toString());
            return calls.size() == 1 ? account : profile;
        });
    }

    @Test public void usesOfficialIdAndRequestsSignedProperty() throws Exception {
        JsonObject source = property(ID, "{'SKIN':{'url':'https://textures.minecraft.net/texture/example'}}");
        var texture = lookup(USER);
        assertEquals(List.of("https://api.minecraftservices.com/minecraft/profile/lookup/name/" + USER,
                "https://sessionserver.mojang.com/session/minecraft/profile/" + ID + "?unsigned=false"), calls);
        assertEquals(source.get("value").getAsString(), texture.value());
        assertEquals(source.get("signature").getAsString(), texture.signature());
    }

    @Test public void skipsUnsignedProperty() {
        property(ID, "{'SKIN':{'url':'example'}}").remove("signature");
        assertThrows(IOException.class, () -> lookup(USER));
    }

    @Test public void requiresSkinEvenWhenPropertyIsSigned() {
        property(ID, "{'CAPE':{'url':'example'}}");
        assertThrows(IOException.class, () -> lookup(USER));
    }

    @Test public void checksPropertyOwner() {
        property("ffff", "{'SKIN':{'url':'example'}}");
        assertThrows(IOException.class, () -> lookup(USER));
    }

    @Test public void rejectsWrongAccountBeforeSecondRequest() {
        account.addProperty("name", "OtherAccount");
        assertThrows(IOException.class, () -> lookup(USER));
        assertEquals(1, calls.size());
    }

    @Test public void rejectsInvalidConfigBeforeFetching() {
        assertThrows(IOException.class, () -> lookup("../invalid"));
        assertTrue(calls.isEmpty());
    }

    @Test public void handlesMalformedProperty() {
        property(ID, "{}").addProperty("value", "???");
        assertThrows(IOException.class, () -> lookup(USER));
    }
}
