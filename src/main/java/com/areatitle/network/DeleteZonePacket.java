package com.areatitle.network;

import net.minecraft.network.FriendlyByteBuf;

/** Client -> server: delete one region owned by the sender. */
public final class DeleteZonePacket {
    private final String zoneId;

    public DeleteZonePacket(String zoneId) {
        this.zoneId = zoneId == null ? "" : zoneId;
    }

    public DeleteZonePacket(FriendlyByteBuf buf) {
        this.zoneId = buf.readUtf(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(zoneId, 64);
    }

    public String zoneId() {
        return zoneId;
    }
}
