package com.areatitle.client;

import com.areatitle.Areatitle;
import com.areatitle.zone.Zone;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;

/**
 * Client-side sound library. Minecraft's registry is not enough: sounds.json may
 * declare keys that have no registry entry (all vanilla and most mod sounds do),
 * so we merge the registry with every namespace's sounds.json on the client.
 */
public final class SoundCatalog {
    private static List<String> cached;
    private static final Map<String, Boolean> PLAYABLE = new HashMap<>();

    public static List<String> all() {
        if (cached != null) {
            return cached;
        }
        Set<String> ids = new LinkedHashSet<>();
        try {
            BuiltInRegistries.SOUND_EVENT.keySet().forEach(id -> ids.add(id.toString()));
        } catch (Exception exception) {
            Areatitle.LOGGER.warn("Could not read the sound registry", exception);
        }
        try {
            ResourceManager resources = Minecraft.getInstance().getResourceManager();
            for (String namespace : resources.getNamespaces()) {
                ResourceLocation location = new ResourceLocation(namespace, "sounds.json");
                for (Resource resource : resources.getResourceStack(location)) {
                    try (BufferedReader reader = resource.openAsReader()) {
                        JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                        for (String key : json.keySet()) {
                            ids.add(namespace + ":" + key);
                        }
                    } catch (Exception ignored) {
                        // A broken third-party sounds.json must not hide the rest.
                    }
                }
            }
        } catch (Exception exception) {
            Areatitle.LOGGER.warn("Could not scan sounds.json", exception);
        }
        ids.add(Zone.DEFAULT_SOUND);
        List<String> list = new ArrayList<>(ids);
        Collections.sort(list);
        cached = List.copyOf(list);
        return cached;
    }

    public static void invalidate() {
        cached = null;
        PLAYABLE.clear();
    }

    public static List<String> filter(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return all();
        }
        List<String> matches = new ArrayList<>();
        for (String id : all()) {
            if (id.toLowerCase(Locale.ROOT).contains(needle)) {
                matches.add(id);
            }
        }
        return matches;
    }

    /** Resolves a playable event, or null if the id has no usable sounds.json entry. */
    public static SoundEvent resolve(String raw) {
        ResourceLocation id = parse(raw);
        if (id == null) {
            return null;
        }
        try {
            WeighedSoundEvents weighed = Minecraft.getInstance().getSoundManager().getSoundEvent(id);
            if (weighed == null || weighed.getSound(RandomSource.create()) == null) {
                return null;
            }
        } catch (Exception exception) {
            return null;
        }
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.get(id);
        return event == null ? SoundEvent.createVariableRangeEvent(id) : event;
    }

    /** Resolves the requested sound, falling back to the bundled default cue. */
    public static SoundEvent resolveOrFallback(String raw) {
        SoundEvent event = resolve(raw);
        if (event != null) {
            return event;
        }
        return resolve(Zone.DEFAULT_SOUND);
    }

    public static boolean isPlayable(String raw) {
        String key = raw == null ? "" : raw;
        return PLAYABLE.computeIfAbsent(key, id -> resolve(id) != null);
    }

    public static boolean preview(String raw, float volume) {
        SoundEvent event = resolveOrFallback(raw);
        if (event == null) {
            return false;
        }
        SimpleSoundInstance instance = new SimpleSoundInstance(
                event.getLocation(), SoundSource.MASTER, volume, 1.0F,
                SoundInstance.createUnseededRandom(), false, 0,
                SoundInstance.Attenuation.NONE, 0.0D, 0.0D, 0.0D, true);
        Minecraft.getInstance().getSoundManager().play(instance);
        return true;
    }

    public static ResourceLocation parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim();
        if (value.toLowerCase(Locale.ROOT).endsWith(".ogg")) {
            value = value.substring(0, value.length() - 4);
        }
        return ResourceLocation.tryParse(value);
    }

    public static String shortName(String id) {
        if (id == null) {
            return "";
        }
        ResourceLocation location = parse(id);
        return location == null ? id : location.getPath();
    }

    private SoundCatalog() {
    }
}
