package com.areatitle.zone;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A named, axis-aligned 3D region. Bounds are inclusive block coordinates.
 */
public final class Zone {
    public static final String DEFAULT_SOUND = "areatitle:discovery";

    private final UUID id;
    private final UUID owner;
    private String name;
    private final String dimension;
    private final BlockPos min;
    private final BlockPos max;
    private final long createdAt;
    private boolean repeat;
    private boolean fullEffects = true;
    private boolean playSound = true;
    private String soundId = DEFAULT_SOUND;
    private boolean soundRepeat;
    private int soundInterval = 10;
    private final List<ZoneSound> sounds = new ArrayList<>();

    public Zone(UUID id, String name, String dimension, BlockPos a, BlockPos b, long createdAt) {
        this(id, name, dimension, new UUID(0L, 0L), a, b, createdAt);
    }

    public Zone(UUID id, String name, String dimension, UUID owner, BlockPos a, BlockPos b, long createdAt) {
        this(id, name, dimension, owner, a, b, createdAt, false, true, true, DEFAULT_SOUND);
    }

    public Zone(UUID id, String name, String dimension, UUID owner, BlockPos a, BlockPos b, long createdAt,
                boolean repeat, boolean fullEffects, boolean playSound, String soundId) {
        this(id, name, dimension, owner, a, b, createdAt, repeat, fullEffects, playSound, soundId, false, 10);
    }

    public Zone(UUID id, String name, String dimension, UUID owner, BlockPos a, BlockPos b, long createdAt,
                boolean repeat, boolean fullEffects, boolean playSound, String soundId,
                boolean soundRepeat, int soundInterval, List<ZoneSound> cues) {
        this(id, name, dimension, owner, a, b, createdAt, repeat, fullEffects, playSound,
                soundId, soundRepeat, soundInterval);
        setSounds(cues);
    }

    public Zone(UUID id, String name, String dimension, UUID owner, BlockPos a, BlockPos b, long createdAt,
                boolean repeat, boolean fullEffects, boolean playSound, String soundId,
                boolean soundRepeat, int soundInterval) {
        this.id = id;
        this.owner = owner == null ? new UUID(0L, 0L) : owner;
        this.name = name;
        this.dimension = dimension;
        this.min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        this.max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        this.createdAt = createdAt;
        this.repeat = repeat;
        this.fullEffects = fullEffects;
        this.playSound = playSound;
        this.soundId = soundId == null || soundId.isBlank() ? DEFAULT_SOUND : soundId;
        this.sounds.add(new ZoneSound(this.soundId, 0));
        this.soundRepeat = soundRepeat;
        this.soundInterval = Math.max(1, Math.min(300, soundInterval));
    }

    public UUID id() {
        return id;
    }

    public UUID owner() {
        return owner;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String dimension() {
        return dimension;
    }

    public BlockPos min() {
        return min;
    }

    public BlockPos max() {
        return max;
    }

    public long createdAt() {
        return createdAt;
    }

    public boolean repeat() {
        return repeat;
    }

    public void setRepeat(boolean repeat) {
        this.repeat = repeat;
    }

    public boolean fullEffects() {
        return fullEffects;
    }

    public void setFullEffects(boolean fullEffects) {
        this.fullEffects = fullEffects;
    }

    public boolean playSound() {
        return playSound;
    }

    public void setPlaySound(boolean playSound) {
        this.playSound = playSound;
    }

    public String soundId() {
        return soundId;
    }

    public void setSoundId(String soundId) {
        this.soundId = soundId == null || soundId.isBlank() ? DEFAULT_SOUND : soundId;
        if (sounds.isEmpty()) {
            sounds.add(new ZoneSound(this.soundId, 0));
        } else {
            sounds.set(0, new ZoneSound(this.soundId, sounds.get(0).delaySeconds()));
        }
    }

    /** Cue list, first entry is the primary sound. Never empty. */
    public List<ZoneSound> sounds() {
        return List.copyOf(sounds);
    }

    public void setSounds(List<ZoneSound> cues) {
        sounds.clear();
        if (cues != null) {
            for (ZoneSound cue : cues) {
                if (cue != null && sounds.size() < 16) {
                    sounds.add(cue);
                }
            }
        }
        if (sounds.isEmpty()) {
            sounds.add(new ZoneSound(DEFAULT_SOUND, 0));
        }
        this.soundId = sounds.get(0).soundId();
    }

    public String primarySound() {
        return sounds.isEmpty() ? soundId : sounds.get(0).soundId();
    }

    public int primaryDelay() {
        return sounds.isEmpty() ? 0 : sounds.get(0).delaySeconds();
    }

    public int soundCount() {
        return sounds.size();
    }

    public boolean soundRepeat() {
        return soundRepeat;
    }

    public void setSoundRepeat(boolean soundRepeat) {
        this.soundRepeat = soundRepeat;
    }

    public int soundInterval() {
        return soundInterval;
    }

    public void setSoundInterval(int soundInterval) {
        this.soundInterval = Math.max(1, Math.min(300, soundInterval));
    }

    public boolean contains(double x, double y, double z) {
        return x >= min.getX() && x < max.getX() + 1.0D
                && y >= min.getY() && y < max.getY() + 1.0D
                && z >= min.getZ() && z < max.getZ() + 1.0D;
    }

    public AABB bounds() {
        return new AABB(min.getX(), min.getY(), min.getZ(),
                max.getX() + 1.0D, max.getY() + 1.0D, max.getZ() + 1.0D);
    }

    public long volume() {
        return (long) (max.getX() - min.getX() + 1) * (max.getY() - min.getY() + 1) * (max.getZ() - min.getZ() + 1);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.putUUID("owner", owner);
        tag.putString("name", name);
        tag.putString("dimension", dimension);
        tag.putLong("min", min.asLong());
        tag.putLong("max", max.asLong());
        tag.putLong("createdAt", createdAt);
        tag.putBoolean("repeat", repeat);
        tag.putBoolean("fullEffects", fullEffects);
        tag.putBoolean("playSound", playSound);
        tag.putString("soundId", soundId);
        tag.putBoolean("soundRepeat", soundRepeat);
        tag.putInt("soundInterval", soundInterval);
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (ZoneSound cue : sounds) {
            CompoundTag entry = new CompoundTag();
            entry.putString("sound", cue.soundId());
            entry.putInt("delay", cue.delaySeconds());
            list.add(entry);
        }
        tag.put("sounds", list);
        return tag;
    }

    public static Zone load(CompoundTag tag) {
        return new Zone(
                tag.getUUID("id"),
                tag.getString("name"),
                tag.getString("dimension"),
                tag.hasUUID("owner") ? tag.getUUID("owner") : new UUID(0L, 0L),
                BlockPos.of(tag.getLong("min")),
                BlockPos.of(tag.getLong("max")),
                tag.getLong("createdAt"),
                tag.getBoolean("repeat"),
                !tag.contains("fullEffects") || tag.getBoolean("fullEffects"),
                !tag.contains("playSound") || tag.getBoolean("playSound"),
                tag.getString("soundId"),
                tag.getBoolean("soundRepeat"),
                tag.contains("soundInterval") ? tag.getInt("soundInterval") : 10,
                readSounds(tag));
    }

    private static List<ZoneSound> readSounds(CompoundTag tag) {
        if (!tag.contains("sounds", net.minecraft.nbt.Tag.TAG_LIST)) {
            return List.of();
        }
        List<ZoneSound> list = new ArrayList<>();
        net.minecraft.nbt.ListTag entries = tag.getList("sounds", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size() && i < 16; i++) {
            CompoundTag entry = entries.getCompound(i);
            list.add(new ZoneSound(entry.getString("sound"),
                    entry.contains("delay") ? entry.getInt("delay") : 0));
        }
        return list;
    }

    public String describe() {
        return name + " [" + min.getX() + "," + min.getY() + "," + min.getZ() + " -> "
                + max.getX() + "," + max.getY() + "," + max.getZ() + "] in " + dimension;
    }

    @Override
    public String toString() {
        return describe();
    }

    public static String dimensionId(Level level) {
        return level.dimension().location().toString();
    }
}
