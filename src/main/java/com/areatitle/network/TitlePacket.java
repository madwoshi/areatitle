package com.areatitle.network;

import com.areatitle.zone.ZoneSound;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client: show one discovery card.
 */
public final class TitlePacket {
    private final String kickerKey;
    private final Component title;
    private final String subtitleKey;
    private final String code;
    private final int accent;
    private final String soundId;
    private final float volume;
    private final float pitch;
    private final boolean playSound;
    private final boolean plain;
    private final List<ZoneSound> sounds;

    public TitlePacket(String kickerKey, Component title, String subtitleKey, String code,
                       int accent, String soundId, float volume, float pitch, boolean playSound,
                       boolean plain) {
        this(kickerKey, title, subtitleKey, code, accent, soundId, volume, pitch, playSound, plain,
                List.of(new ZoneSound(soundId, 0)));
    }

    public TitlePacket(String kickerKey, Component title, String subtitleKey, String code,
                       int accent, String soundId, float volume, float pitch, boolean playSound,
                       boolean plain, List<ZoneSound> sounds) {
        this.kickerKey = kickerKey;
        this.title = title == null ? Component.empty() : title;
        this.subtitleKey = subtitleKey;
        this.code = code == null ? "" : code;
        this.accent = accent;
        this.soundId = soundId == null ? "" : soundId;
        this.volume = volume;
        this.pitch = pitch;
        this.playSound = playSound;
        this.plain = plain;
        this.sounds = sounds == null ? List.of() : List.copyOf(sounds);
    }

    public TitlePacket(FriendlyByteBuf buf) {
        this.kickerKey = buf.readUtf(96);
        Component read = buf.readComponent();
        this.title = read == null ? Component.empty() : read;
        this.subtitleKey = buf.readUtf(96);
        this.code = buf.readUtf(96);
        this.accent = buf.readInt();
        this.soundId = buf.readUtf(160);
        this.volume = buf.readFloat();
        this.pitch = buf.readFloat();
        this.playSound = buf.readBoolean();
        this.plain = buf.readBoolean();
        int count = Math.min(buf.readVarInt(), 16);
        List<ZoneSound> cues = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            cues.add(new ZoneSound(buf.readUtf(160), buf.readVarInt()));
        }
        this.sounds = List.copyOf(cues);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(kickerKey, 96);
        buf.writeComponent(title);
        buf.writeUtf(subtitleKey, 96);
        buf.writeUtf(code, 96);
        buf.writeInt(accent);
        buf.writeUtf(soundId, 160);
        buf.writeFloat(volume);
        buf.writeFloat(pitch);
        buf.writeBoolean(playSound);
        buf.writeBoolean(plain);
        buf.writeVarInt(sounds.size());
        for (ZoneSound cue : sounds) {
            buf.writeUtf(cue.soundId(), 160);
            buf.writeVarInt(cue.delaySeconds());
        }
    }

    public String kickerKey() {
        return kickerKey;
    }

    public Component title() {
        return title;
    }

    public String subtitleKey() {
        return subtitleKey;
    }

    public String code() {
        return code;
    }

    public int accent() {
        return accent;
    }

    public String soundId() {
        return soundId;
    }

    public float volume() {
        return volume;
    }

    public float pitch() {
        return pitch;
    }

    public boolean playSound() {
        return playSound;
    }

    /** Plain style: one large white title only, no kicker/subtitle/divider/code/decorations. */
    public boolean plain() {
        return plain;
    }

    public List<ZoneSound> sounds() {
        return sounds;
    }
}
