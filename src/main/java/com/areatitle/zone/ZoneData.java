package com.areatitle.zone;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * World-scoped storage for all mapped regions.
 */
public final class ZoneData extends SavedData {
    public static final String DATA_NAME = "areatitle_zones";

    private final Map<UUID, Zone> zones = new LinkedHashMap<>();

    public static ZoneData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(ZoneData::load, ZoneData::new, DATA_NAME);
    }

    public static ZoneData load(CompoundTag tag) {
        ZoneData data = new ZoneData();
        ListTag list = tag.getList("zones", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            try {
                Zone zone = Zone.load(list.getCompound(i));
                data.zones.put(zone.id(), zone);
            } catch (RuntimeException ignored) {
                // Skip malformed entries rather than losing the whole file.
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Zone zone : zones.values()) {
            list.add(zone.save());
        }
        tag.put("zones", list);
        return tag;
    }

    public Collection<Zone> all() {
        return zones.values();
    }

    public List<Zone> inDimension(String dimension) {
        List<Zone> out = new ArrayList<>();
        for (Zone zone : zones.values()) {
            if (zone.dimension().equals(dimension)) {
                out.add(zone);
            }
        }
        return out;
    }

    public Zone get(UUID id) {
        return zones.get(id);
    }

    public void add(Zone zone) {
        zones.put(zone.id(), zone);
        setDirty();
    }

    /** Marks the data dirty after a Zone's mutable fields were changed in place. */
    public void touch() {
        setDirty();
    }

    public boolean remove(UUID id) {
        if (zones.remove(id) != null) {
            setDirty();
            return true;
        }
        return false;
    }

    public boolean rename(UUID id, String name) {
        Zone zone = zones.get(id);
        if (zone == null) {
            return false;
        }
        zone.setName(name);
        setDirty();
        return true;
    }

    public Zone findContaining(String dimension, double x, double y, double z) {
        for (Zone zone : zones.values()) {
            if (zone.dimension().equals(dimension) && zone.contains(x, y, z)) {
                return zone;
            }
        }
        return null;
    }

    /** Smallest containing zone, so nested regions behave predictably. */
    public Zone findInnermost(String dimension, double x, double y, double z) {
        Zone best = null;
        for (Zone zone : zones.values()) {
            if (zone.dimension().equals(dimension) && zone.contains(x, y, z)) {
                if (best == null || zone.volume() < best.volume()) {
                    best = zone;
                }
            }
        }
        return best;
    }
}
