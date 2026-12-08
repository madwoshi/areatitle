package com.areatitle.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Client -> server: confirm the name of the region currently being edited.
 */
public final class ZoneNamePacket {
    private final String name;

    public ZoneNamePacket(String name) {
        this.name = name;
    }

    public ZoneNamePacket(FriendlyByteBuf buf) {
        this.name = buf.readUtf(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(name, 64);
    }

    public String name() {
        return name;
    }
}
