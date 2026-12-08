package com.areatitle.network;

import com.areatitle.Areatitle;
import com.areatitle.client.ClientPacketHandler;
import com.areatitle.zone.Zone;
import com.areatitle.server.ZoneManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Areatitle.MODID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(TitlePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TitlePacket::encode)
                .decoder(TitlePacket::new)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientPacketHandler.handleTitle(msg)));
                    ctx.get().setPacketHandled(true);
                })
                .add();

        CHANNEL.messageBuilder(RegionSyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RegionSyncPacket::encode)
                .decoder(RegionSyncPacket::new)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientPacketHandler.handleRegions(msg)));
                    ctx.get().setPacketHandled(true);
                })
                .add();

        CHANNEL.messageBuilder(SelectionPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SelectionPacket::encode)
                .decoder(SelectionPacket::new)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientPacketHandler.handleSelection(msg)));
                    ctx.get().setPacketHandled(true);
                })
                .add();

        CHANNEL.messageBuilder(OpenNameScreenPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenNameScreenPacket::encode)
                .decoder(OpenNameScreenPacket::new)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientPacketHandler.handleOpenNameScreen(msg)));
                    ctx.get().setPacketHandled(true);
                })
                .add();

        CHANNEL.messageBuilder(ZoneNamePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ZoneNamePacket::encode)
                .decoder(ZoneNamePacket::new)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().enqueueWork(() -> handleNameConfirmation(msg, ctx.get().getSender()));
                    ctx.get().setPacketHandled(true);
                })
                .add();

        CHANNEL.messageBuilder(SaveZonePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SaveZonePacket::encode)
                .decoder(SaveZonePacket::new)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().enqueueWork(() -> handleSaveZone(msg, ctx.get().getSender()));
                    ctx.get().setPacketHandled(true);
                })
                .add();

        CHANNEL.messageBuilder(DeleteZonePacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DeleteZonePacket::encode)
                .decoder(DeleteZonePacket::new)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().enqueueWork(() -> handleDeleteZone(msg, ctx.get().getSender()));
                    ctx.get().setPacketHandled(true);
                })
                .add();

        CHANNEL.messageBuilder(OpenManagerPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenManagerPacket::encode)
                .decoder(OpenManagerPacket::new)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientPacketHandler.handleOpenManager(msg)));
                    ctx.get().setPacketHandled(true);
                })
                .add();
    }

    private static void handleNameConfirmation(ZoneNamePacket packet, ServerPlayer player) {
        if (player == null) {
            return;
        }
        ZoneManager.createZoneFromPending(player, packet.name());
    }

    private static void handleSaveZone(SaveZonePacket packet, ServerPlayer player) {
        if (player != null) {
            ZoneManager.saveZone(player, packet);
        }
    }

    private static void handleDeleteZone(DeleteZonePacket packet, ServerPlayer player) {
        if (player != null) {
            ZoneManager.deleteZoneById(player, packet.zoneId());
        }
    }

    public static void sendOpenNameScreen(ServerPlayer player, net.minecraft.core.BlockPos pos1,
                                          net.minecraft.core.BlockPos pos2, String dimension, String suggested) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new OpenNameScreenPacket(pos1, pos2, dimension, suggested));
    }

    public static void sendTitle(ServerPlayer player, TitlePacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendRegions(ServerPlayer player, List<Zone> zones) {
        List<ZoneView> views = new ArrayList<>(zones.size());
        for (Zone zone : zones) {
            views.add(ZoneView.of(zone));
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new RegionSyncPacket(Zone.dimensionId(player.level()), views));
    }

    public static void sendSelection(ServerPlayer player, BlockPos pos1, BlockPos pos2) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SelectionPacket(Zone.dimensionId(player.level()), pos1, pos2));
    }

    public static void sendNameToServer(String name) {
        CHANNEL.sendToServer(new ZoneNamePacket(name));
    }

    public static void sendSaveZone(SaveZonePacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendDeleteZone(String zoneId) {
        CHANNEL.sendToServer(new DeleteZonePacket(zoneId));
    }

    public static void sendOpenManager(ServerPlayer player, List<Zone> zones) {
        List<ZoneView> views = new ArrayList<>(zones.size());
        for (Zone zone : zones) {
            views.add(ZoneView.of(zone));
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenManagerPacket(views));
    }

    private ModNetwork() {
    }
}
