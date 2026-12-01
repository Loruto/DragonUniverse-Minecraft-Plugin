package com.kodari.dragonuniverse.visual;

import java.util.UUID;

/** Main-thread state for one hosted resource pack offer to one player. */
public final class HostedPackRequest {
    private final UUID id = UUID.randomUUID();
    private String status = "REQUESTED";
    private final String offeredHash;

    public HostedPackRequest() { this(""); }
    public HostedPackRequest(String offeredHash) { this.offeredHash = offeredHash; }
    public boolean loadedHash(String expected) {
        return !expected.isBlank() && expected.equalsIgnoreCase(offeredHash) && loaded();
    }

    public UUID id() {
        return id;
    }

    public String status() {
        return status;
    }

    public boolean loaded() {
        return "SUCCESSFULLY_LOADED".equals(status);
    }

    public void acknowledge(UUID packId, String clientStatus) {
        if (id.equals(packId)) {
            status = clientStatus;
        }
    }
}
