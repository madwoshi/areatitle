package com.areatitle.network;

import com.areatitle.zone.ZoneSound;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Server -> client: open the region manager with every region owned by the player. */
public final class OpenManagerPacket {
    private final List<ZoneView> zones;

    public OpenManagerPacket(List<ZoneView> zones) {
        this.zones = List.copyOf(zones);
    }

    public OpenManagerPacket(FriendlyByteBuf buf) {
        int count = Math.min(buf.readVarInt(), 2048);
        List<ZoneView> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            UUID id = buf.readUUID();
            String name = buf.readUtf(96);
            String dimension = buf.readUtf(160);
            BlockPos min = buf.readBlockPos();
            BlockPos max = buf.readBlockPos();
            boolean repeat = buf.readBoolean();
            boolean fullEffects = buf.readBoolean();
            boolean playSound = buf.readBoolean();
            String soundId = buf.readUtf(160);
            boolean soundRepeat = buf.readBoolean();
            int soundInterval = buf.readVarInt();
            int cueCount = Math.min(buf.readVarInt(), 16);
            List<ZoneSound> cues = new ArrayList<>(cueCount);
            for (int c = 0; c < cueCount; c++) {
                cues.add(new ZoneSound(buf.readUtf(160), buf.readVarInt()));
            }
            list.add(new ZoneView(id, name, dimension, min, max, repeat, fullEffects, playSound, soundId,
                    soundRepeat, soundInterval, cues));
        }
        this.zones = List.copyOf(list);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(zones.size());
        for (ZoneView zone : zones) {
            buf.writeUUID(zone.id());
            buf.writeUtf(zone.name(), 96);
            buf.writeUtf(zone.dimension(), 160);
            buf.writeBlockPos(zone.min());
            buf.writeBlockPos(zone.max());
            buf.writeBoolean(zone.repeat());
            buf.writeBoolean(zone.fullEffects());
            buf.writeBoolean(zone.playSound());
            buf.writeUtf(zone.soundId(), 160);
            buf.writeBoolean(zone.soundRepeat());
            buf.writeVarInt(zone.soundInterval());
            buf.writeVarInt(zone.sounds().size());
            for (ZoneSound cue : zone.sounds()) {
                buf.writeUtf(cue.soundId(), 160);
                buf.writeVarInt(cue.delaySeconds());
            }
        }
    }

    public List<ZoneView> zones() {
        return zones;
    }
}
