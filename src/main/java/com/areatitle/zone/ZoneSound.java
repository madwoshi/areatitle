package com.areatitle.zone;

/** A sound in a region's cue list. Delay is measured from entering the region. */
public record ZoneSound(String soundId, int delaySeconds) {
    public ZoneSound {
        soundId = soundId == null || soundId.isBlank() ? Zone.DEFAULT_SOUND : soundId;
        delaySeconds = Math.max(0, Math.min(300, delaySeconds));
    }
}
