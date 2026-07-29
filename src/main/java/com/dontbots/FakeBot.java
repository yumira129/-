package com.dontbots;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** A single fake player. Lives only in packets, never touches the world. */
public class FakeBot {

    private final String name;
    private final UUID uuid;
    private final String persona;

    private String skinValue;
    private String skinSignature;
    private int ping;
    private long lastSpoke;

    public FakeBot(String name, String persona) {
        this.name = name;
        this.persona = persona == null ? "regular minecraft player" : persona;
        // Same UUID scheme as offline-mode players, so the entry looks legit.
        this.uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        this.ping = 40;
    }

    public String getName() {
        return name;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getPersona() {
        return persona;
    }

    public int getPing() {
        return ping;
    }

    public void setPing(int ping) {
        this.ping = ping;
    }

    public String getSkinValue() {
        return skinValue;
    }

    public String getSkinSignature() {
        return skinSignature;
    }

    public void setSkin(String value, String signature) {
        this.skinValue = value;
        this.skinSignature = signature;
    }

    public boolean hasSkin() {
        return skinValue != null && signatureOk();
    }

    private boolean signatureOk() {
        return skinSignature != null && !skinSignature.isEmpty();
    }

    public long getLastSpoke() {
        return lastSpoke;
    }

    public void markSpoke() {
        this.lastSpoke = System.currentTimeMillis();
    }

    @Override
    public String toString() {
        return name;
    }
}
