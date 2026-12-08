package com.areatitle.title;

import com.areatitle.zone.ZoneSound;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * A title that has not been sent yet. Dedupe keys avoid stacking the same discovery twice.
 * Sound and style are resolved on the server so per-region settings survive to the client.
 */
public record PendingTitle(String dedupeKey, String kickerKey, Component title,
                           String subtitleKey, String code, int accent, float pitch,
                           boolean plain, String soundId, boolean playSound,
                           List<ZoneSound> sounds) {
    public PendingTitle {
        sounds = sounds == null ? List.of() : List.copyOf(sounds);
    }

    /** Legacy single-cue constructor. */
    public PendingTitle(String dedupeKey, String kickerKey, Component title, String subtitleKey,
                        String code, int accent, float pitch, boolean plain, String soundId,
                        boolean playSound) {
        this(dedupeKey, kickerKey, title, subtitleKey, code, accent, pitch, plain, soundId,
                playSound, List.of(new ZoneSound(soundId, 0)));
    }
}
