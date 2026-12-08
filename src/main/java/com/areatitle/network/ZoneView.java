package com.areatitle.network;

import com.areatitle.zone.Zone;
import com.areatitle.zone.ZoneSound;
import net.minecraft.core.BlockPos;

import java.util.List;
import java.util.UUID;

/** Lightweight region DTO used by the manager GUI and the world preview. */
public record ZoneView(UUID id, String name, String dimension, BlockPos min, BlockPos max,
                       boolean repeat, boolean fullEffects, boolean playSound, String soundId,
                       boolean soundRepeat, int soundInterval, List<ZoneSound> sounds) {
    public ZoneView {
        sounds = sounds == null ? List.of() : List.copyOf(sounds);
    }

    /** Legacy constructor: one cue at zero delay. */
    public ZoneView(UUID id, String name, String dimension, BlockPos min, BlockPos max,
                    boolean repeat, boolean fullEffects, boolean playSound, String soundId,
                    boolean soundRepeat, int soundInterval) {
        this(id, name, dimension, min, max, repeat, fullEffects, playSound, soundId,
                soundRepeat, soundInterval, List.of(new ZoneSound(soundId, 0)));
    }

    public static ZoneView of(Zone zone) {
        return new ZoneView(zone.id(), zone.name(), zone.dimension(), zone.min(), zone.max(),
                zone.repeat(), zone.fullEffects(), zone.playSound(), zone.soundId(),
                zone.soundRepeat(), zone.soundInterval(), zone.sounds());
    }
}
