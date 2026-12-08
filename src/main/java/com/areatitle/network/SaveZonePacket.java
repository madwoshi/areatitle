package com.areatitle.network;

import com.areatitle.zone.ZoneSound;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * Client -> server: create (empty zoneId) or update an existing region.
 */
public final class SaveZonePacket {
    private final String zoneId;
    private final String name;
    private final boolean repeat;
    private final boolean fullEffects;
    private final boolean playSound;
    private final String soundId;
    private final boolean soundRepeat;
    private final int soundInterval;
    private final List<ZoneSound> sounds;

    public SaveZonePacket(String zoneId, String name, boolean repeat, boolean fullEffects,
                          boolean playSound, String soundId) {
        this(zoneId, name, repeat, fullEffects, playSound, soundId, false, 10);
    }

    public SaveZonePacket(String zoneId, String name, boolean repeat, boolean fullEffects,
                          boolean playSound, String soundId, boolean soundRepeat, int soundInterval) {
        this(zoneId, name, repeat, fullEffects, playSound, soundId, soundRepeat, soundInterval,
                List.of(new ZoneSound(soundId, 0)));
    }

    public SaveZonePacket(String zoneId, String name, boolean repeat, boolean fullEffects,
                          boolean playSound, String soundId, boolean soundRepeat, int soundInterval,
                          List<ZoneSound> sounds) {
        this.zoneId = zoneId == null ? "" : zoneId;
        this.name = name == null ? "" : name;
        this.repeat = repeat;
        this.fullEffects = fullEffects;
        this.playSound = playSound;
        this.soundId = soundId == null ? "" : soundId;
        this.soundRepeat = soundRepeat;
        this.soundInterval = soundInterval;
        this.sounds = sounds == null ? List.of() : List.copyOf(sounds);
    }

    public SaveZonePacket(FriendlyByteBuf buf) {
        this.zoneId = buf.readUtf(64);
        this.name = buf.readUtf(96);
        this.repeat = buf.readBoolean();
        this.fullEffects = buf.readBoolean();
        this.playSound = buf.readBoolean();
        this.soundId = buf.readUtf(160);
        this.soundRepeat = buf.readBoolean();
        this.soundInterval = buf.readVarInt();
        int count = Math.min(buf.readVarInt(), 16);
        List<ZoneSound> cues = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            cues.add(new ZoneSound(buf.readUtf(160), buf.readVarInt()));
        }
        this.sounds = List.copyOf(cues);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(zoneId, 64);
        buf.writeUtf(name, 96);
        buf.writeBoolean(repeat);
        buf.writeBoolean(fullEffects);
        buf.writeBoolean(playSound);
        buf.writeUtf(soundId, 160);
        buf.writeBoolean(soundRepeat);
        buf.writeVarInt(soundInterval);
        buf.writeVarInt(sounds.size());
        for (ZoneSound cue : sounds) {
            buf.writeUtf(cue.soundId(), 160);
            buf.writeVarInt(cue.delaySeconds());
        }
    }

    public String zoneId() { return zoneId; }
    public String name() { return name; }
    public boolean repeat() { return repeat; }
    public boolean fullEffects() { return fullEffects; }
    public boolean playSound() { return playSound; }
    public String soundId() { return soundId; }
    public boolean soundRepeat() { return soundRepeat; }
    public int soundInterval() { return soundInterval; }
    public List<ZoneSound> sounds() { return sounds; }
}
