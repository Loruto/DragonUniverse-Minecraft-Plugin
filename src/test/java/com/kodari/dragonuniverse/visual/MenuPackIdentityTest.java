package com.kodari.dragonuniverse.visual;

import org.junit.Test;
import java.util.UUID;
import static org.junit.Assert.*;

public class MenuPackIdentityTest {
    @Test public void menuArtworkNeedsTheAcknowledgedMatchingHash() {
        var old = new HostedPackRequest("old");
        old.acknowledge(old.id(),"SUCCESSFULLY_LOADED");
        assertFalse(old.loadedHash("new"));
        var next = new HostedPackRequest("NEW");
        assertFalse(next.loadedHash("new"));
        next.acknowledge(UUID.randomUUID(),"SUCCESSFULLY_LOADED");
        assertFalse(next.loadedHash("new"));
        next.acknowledge(next.id(),"SUCCESSFULLY_LOADED");
        assertTrue(next.loadedHash("new"));
        next.acknowledge(next.id(),"DECLINED");
        assertFalse(next.loadedHash("new"));
    }
}
