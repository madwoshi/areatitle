package com.areatitle.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Server -> client: the two corners currently selected with the wand.
 */
public final class SelectionPacket {
    private final String dimension;
    private final BlockPos pos1;
    private final BlockPos pos2;

    public SelectionPacket(String dimension, BlockPos pos1, BlockPos pos2) {
        this.dimension = dimension;
        this.pos1 = pos1;
        this.pos2 = pos2;
    }

    public SelectionPacket(FriendlyByteBuf buf) {
        this.dimension = buf.readUtf(160);
        this.pos1 = buf.readBoolean() ? buf.readBlockPos() : null;
        this.pos2 = buf.readBoolean() ? buf.readBlockPos() : null;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(dimension, 160);
        buf.writeBoolean(pos1 != null);
        if (pos1 != null) {
            buf.writeBlockPos(pos1);
        }
        buf.writeBoolean(pos2 != null);
        if (pos2 != null) {
            buf.writeBlockPos(pos2);
        }
    }

    public String dimension() {
        return dimension;
    }

    public BlockPos pos1() {
        return pos1;
    }

    public BlockPos pos2() {
        return pos2;
    }
}
