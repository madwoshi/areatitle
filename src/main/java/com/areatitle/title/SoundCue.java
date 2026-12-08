package com.areatitle.title;

/** One sound and the number of seconds to wait after entering a region. */
public record SoundCue(String soundId, int delaySeconds) {
    public SoundCue {
        soundId = soundId == null || soundId.isBlank() ? "areatitle:discovery" : soundId;
        delaySeconds = Math.max(0, Math.min(300, delaySeconds));
    }
}
