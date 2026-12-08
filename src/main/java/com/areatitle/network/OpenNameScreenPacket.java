package com.areatitle.network;

import com.areatitle.Areatitle;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Asks the client to open the region naming dialog. The positions travel with
 * the packet, so the dialog does not depend on a container menu being open.
 */
public class OpenNameScreenPacket {
    private final BlockPos pos1;
    private final BlockPos pos2;
    private final String dimension;
    private final String suggestedName;

    public OpenNameScreenPacket(BlockPos pos1, BlockPos pos2, String dimension, String suggestedName) {
        this.pos1 = pos1;
        this.pos2 = pos2;
        this.dimension = dimension;
        this.suggestedName = suggestedName;
    }

    public OpenNameScreenPacket(FriendlyByteBuf buf) {
        this.pos1 = buf.readBlockPos();
        this.pos2 = buf.readBlockPos();
        this.dimension = buf.readUtf(160);
        this.suggestedName = buf.readUtf(160);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos1);
        buf.writeBlockPos(pos2);
        buf.writeUtf(dimension, 160);
        buf.writeUtf(suggestedName, 160);
    }

    public BlockPos pos1() {
        return pos1;
    }

    public BlockPos pos2() {
        return pos2;
    }

    public String dimension() {
        return dimension;
    }

    public String suggestedName() {
        return suggestedName;
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.areatitle.client.ClientPacketHandler.handleOpenNameScreen(this)));
        context.setPacketHandled(true);
    }
}
