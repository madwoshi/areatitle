package com.areatitle.client;

import com.areatitle.network.OpenManagerPacket;
import com.areatitle.network.OpenNameScreenPacket;
import com.areatitle.network.RegionSyncPacket;
import com.areatitle.network.SelectionPacket;
import com.areatitle.network.TitlePacket;
import net.minecraft.client.Minecraft;

/**
 * Client-only bridge used by the network layer through DistExecutor.
 * All handlers are bounced onto the client thread: packet handlers run on the
 * netty thread, and sounds / textures must be touched on the render thread.
 */
public final class ClientPacketHandler {
    public static void handleOpenNameScreen(OpenNameScreenPacket packet) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(
                new ZoneEditScreen(packet.pos1(), packet.pos2(), packet.dimension(), packet.suggestedName(),
                        "", false, true, true, "areatitle:discovery", null)));
    }

    public static void handleOpenManager(OpenManagerPacket packet) {
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(
                new ZoneManagerScreen(packet.zones())));
    }

    public static void handleTitle(TitlePacket packet) {
        Minecraft.getInstance().execute(() -> TitleClientHandler.show(packet));
    }

    public static void handleRegions(RegionSyncPacket packet) {
        Minecraft.getInstance().execute(() -> ZoneClientCache.setRegions(packet));
    }

    public static void handleSelection(SelectionPacket packet) {
        Minecraft.getInstance().execute(() -> ZoneClientCache.setSelection(packet));
    }

    private ClientPacketHandler() {
    }
}
