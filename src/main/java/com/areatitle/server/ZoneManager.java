package com.areatitle.server;

import com.areatitle.Areatitle;
import com.areatitle.Config;
import com.areatitle.network.ModNetwork;
import com.areatitle.network.SaveZonePacket;
import com.areatitle.title.PendingTitle;
import com.areatitle.zone.Zone;
import com.areatitle.zone.ZoneSound;
import com.areatitle.zone.ZoneData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side discovery tracking, region selection state and region CRUD.
 */
public final class ZoneManager {
    private static final String P_EDIT_DIM = "areatitle.edit_dim";
    private static final String P_POS1 = "areatitle.pos1";
    private static final String P_POS2 = "areatitle.pos2";
    private static final String P_VISITED_DIMS = "areatitle.visited_dims";
    private static final String P_VISITED_BIOMES = "areatitle.visited_biomes";
    private static final String P_VISITED_ZONES = "areatitle.visited_zones";

    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    // ---------------------------------------------------------------- lifecycle

    public static void onLogin(ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
        initSession(player);
    }

    public static void onLogout(ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
    }

    public static void onRespawn(ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
        sendSync(player);
    }

    public static void onDimensionChanged(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            initSession(player);
            return;
        }
        String dimension = Zone.dimensionId(player.level());
        if (dimension.equals(session.dimension)) {
            return;
        }
        switchDimension(player, session, dimension);
    }

    public static void onServerStopped() {
        SESSIONS.clear();
    }

    private static Session initSession(ServerPlayer player) {
        Session session = new Session();
        session.dimension = Zone.dimensionId(player.level());
        session.nextAllowedTick = player.tickCount;
        // On the initial join we only want the dimension card. Seed the current
        // biome/region so the first polling pass does not immediately queue a
        // second card on top of "Overworld".
        Zone current = ZoneData.get(player.server).findInnermost(
                session.dimension, player.getX(), player.getY(), player.getZ());
        session.currentZone = current == null ? null : current.id();
        session.lastBiome = player.serverLevel().getBiome(player.blockPosition()).unwrapKey().orElse(null);
        SESSIONS.put(player.getUUID(), session);
        sendSync(player);
        if (Config.ANNOUNCE_DIMENSIONS.get()) {
            String id = player.level().dimension().location().toString();
            if (!isVisited(player, P_VISITED_DIMS, id)) {
                markVisited(player, P_VISITED_DIMS, id);
                enqueue(session, TitleDispatcher.dimension(player));
            }
        }
        return session;
    }

    private static void switchDimension(ServerPlayer player, Session session, String dimension) {
        session.dimension = dimension;
        // Seed the biome/region already under the player so arriving in a new
        // dimension shows only the dimension card, not a biome card on top of it.
        Zone current = ZoneData.get(player.server).findInnermost(
                dimension, player.getX(), player.getY(), player.getZ());
        session.currentZone = current == null ? null : current.id();
        session.lastBiome = player.serverLevel().getBiome(player.blockPosition()).unwrapKey().orElse(null);
        session.queue.clear();
        session.nextAllowedTick = player.tickCount + 10;
        sendSync(player);
        if (Config.ANNOUNCE_DIMENSIONS.get()) {
            String id = player.level().dimension().location().toString();
            if (!isVisited(player, P_VISITED_DIMS, id)) {
                markVisited(player, P_VISITED_DIMS, id);
                enqueue(session, TitleDispatcher.dimension(player));
            }
        }
    }

    // ------------------------------------------------------------------- tick

    public static void tick(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            session = initSession(player);
        }
        String dimension = Zone.dimensionId(player.level());
        if (!dimension.equals(session.dimension)) {
            switchDimension(player, session, dimension);
            return;
        }
        if (player.tickCount % 5 == 0) {
            checkZone(player, session);
        }
        if (player.tickCount % 20 == 0) {
            checkBiome(player, session);
        }
        processQueue(player, session);
    }

    private static void checkZone(ServerPlayer player, Session session) {
        Zone zone = ZoneData.get(player.server).findInnermost(
                session.dimension, player.getX(), player.getY(), player.getZ());
        UUID id = zone == null ? null : zone.id();
        if (Objects.equals(id, session.currentZone)) {
            return;
        }
        session.currentZone = id;
        if (zone == null || !Config.ANNOUNCE_ZONES.get()) {
            return;
        }
        if (zone.repeat() || Config.REPEAT_ZONE_TITLES.get()
                || !isVisited(player, P_VISITED_ZONES, id.toString())) {
            markVisited(player, P_VISITED_ZONES, id.toString());
            boolean playSound = shouldPlayZoneSound(session, zone);
            enqueue(session, TitleDispatcher.zone(zone, playSound));
        }
    }

    /**
     * Server-side retrigger gate. A region can either allow its cue to fire on
     * every entry, or hold it back for a configurable number of seconds so a
     * player walking in and out of the border does not spam the sound.
     */
    private static boolean shouldPlayZoneSound(Session session, Zone zone) {
        if (!Config.PLAY_SOUND.get() || !zone.playSound()) {
            return false;
        }
        if (zone.soundRepeat()) {
            session.zoneSoundAt.put(zone.id(), System.currentTimeMillis());
            return true;
        }
        long now = System.currentTimeMillis();
        Long last = session.zoneSoundAt.get(zone.id());
        long interval = Math.max(1, zone.soundInterval()) * 1000L;
        if (last != null && now - last < interval) {
            return false;
        }
        session.zoneSoundAt.put(zone.id(), now);
        return true;
    }

    private static void checkBiome(ServerPlayer player, Session session) {
        Holder<Biome> holder = player.serverLevel().getBiome(player.blockPosition());
        ResourceKey<Biome> key = holder.unwrapKey().orElse(null);
        if (Objects.equals(key, session.lastBiome)) {
            return;
        }
        session.lastBiome = key;
        if (key == null || !Config.ANNOUNCE_BIOMES.get()) {
            return;
        }
        String id = key.location().toString();
        // A player-owned region always wins over the biome card. Mark the biome
        // as seen so it does not pop up later when the player leaves the region.
        Zone region = ZoneData.get(player.server).findInnermost(
                session.dimension, player.getX(), player.getY(), player.getZ());
        if (region != null) {
            markVisited(player, P_VISITED_BIOMES, id);
            return;
        }
        if (!isVisited(player, P_VISITED_BIOMES, id)) {
            markVisited(player, P_VISITED_BIOMES, id);
            enqueue(session, TitleDispatcher.biome(player, holder));
        }
    }

    private static void enqueue(Session session, PendingTitle pending) {
        if (session.queue.size() >= 12) {
            return;
        }
        // A region card always wins over a biome card that was queued for the
        // same moment; drop the plain biome entry instead of showing both.
        if ("areatitle.kicker.zone".equals(pending.kickerKey())) {
            session.queue.removeIf(queued -> "areatitle.kicker.biome".equals(queued.kickerKey()));
        }
        for (PendingTitle queued : session.queue) {
            if (queued.dedupeKey().equals(pending.dedupeKey())) {
                return;
            }
        }
        session.queue.addLast(pending);
    }

    private static void processQueue(ServerPlayer player, Session session) {
        if (session.queue.isEmpty() || player.tickCount < session.nextAllowedTick) {
            return;
        }
        PendingTitle next = session.queue.pollFirst();
        if (next == null) {
            return;
        }
        TitleDispatcher.sendNow(player, next);
        session.nextAllowedTick = player.tickCount + Math.max(0, Config.TITLE_COOLDOWN_TICKS.get());
    }

    // ------------------------------------------------------------------- sync

    public static void sendSync(ServerPlayer player) {
        ZoneData data = ZoneData.get(player.server);
        ModNetwork.sendRegions(player, data.inDimension(Zone.dimensionId(player.level())));
        ModNetwork.sendSelection(player, getCorner1(player), getCorner2(player));
    }

    public static void sendRegions(ServerPlayer player) {
        ZoneData data = ZoneData.get(player.server);
        ModNetwork.sendRegions(player, data.inDimension(Zone.dimensionId(player.level())));
    }

    // -------------------------------------------------------------- selection

    public static void prepareEditSession(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        String dimension = Zone.dimensionId(player.level());
        if (!dimension.equals(data.getString(P_EDIT_DIM))) {
            data.remove(P_POS1);
            data.remove(P_POS2);
            data.putString(P_EDIT_DIM, dimension);
            ModNetwork.sendSelection(player, null, null);
        }
    }

    public static void setCorner1(ServerPlayer player, BlockPos pos) {
        CompoundTag data = player.getPersistentData();
        prepareEditSession(player);
        data.putLong(P_POS1, pos.asLong());
        data.remove(P_POS2);
        Areatitle.LOGGER.debug("{} set region corner 1 at {}", player.getName().getString(), pos);
    }

    public static void setCorner2(ServerPlayer player, BlockPos pos) {
        CompoundTag data = player.getPersistentData();
        prepareEditSession(player);
        data.putLong(P_POS2, pos.asLong());
        Areatitle.LOGGER.debug("{} set region corner 2 at {}", player.getName().getString(), pos);
    }

    public static BlockPos getCorner1(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!Zone.dimensionId(player.level()).equals(data.getString(P_EDIT_DIM))) {
            return null;
        }
        return data.contains(P_POS1) ? BlockPos.of(data.getLong(P_POS1)) : null;
    }

    public static BlockPos getCorner2(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!Zone.dimensionId(player.level()).equals(data.getString(P_EDIT_DIM))) {
            return null;
        }
        return data.contains(P_POS2) ? BlockPos.of(data.getLong(P_POS2)) : null;
    }

    public static void clearCorners(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        data.remove(P_POS1);
        data.remove(P_POS2);
        ModNetwork.sendSelection(player, null, null);
    }

    public static void openNamingMenu(ServerPlayer player, BlockPos pos1, BlockPos pos2) {
        openZoneEditor(player, pos1, pos2);
    }

    public static void openZoneEditor(ServerPlayer player, BlockPos pos1, BlockPos pos2) {
        String dimension = Zone.dimensionId(player.level());
        String suggested = suggestName(player, pos1, pos2);
        ModNetwork.sendOpenNameScreen(player, pos1, pos2, dimension, suggested);
    }

    /** Opens the region manager for everything owned by this player. */
    public static void openManager(ServerPlayer player) {
        List<Zone> owned = new ArrayList<>();
        for (Zone zone : ZoneData.get(player.server).all()) {
            if (zone.owner().equals(player.getUUID())) {
                owned.add(zone);
            }
        }
        owned.sort(Comparator.comparing(Zone::dimension)
                .thenComparing(Zone::name, String.CASE_INSENSITIVE_ORDER));
        ModNetwork.sendOpenManager(player, owned);
    }

    public static String suggestName(ServerPlayer player, BlockPos pos1, BlockPos pos2) {
        BlockPos center = new BlockPos(
                (pos1.getX() + pos2.getX()) / 2,
                (pos1.getY() + pos2.getY()) / 2,
                (pos1.getZ() + pos2.getZ()) / 2);
        Holder<Biome> biome = player.serverLevel().getBiome(center);
        // Server-side Component#getString() does not resolve translation keys, so use the
        // already-localized-or-prettified biome name directly instead of a lang format.
        String biomeName = TitleDispatcher.biomeComponent(biome).getString();
        return biomeName.length() > 48 ? biomeName.substring(0, 48) : biomeName;
    }

    // -------------------------------------------------------------------- crud

    public static void createZoneFromPending(ServerPlayer player, String rawName) {
        saveZone(player, new SaveZonePacket("", rawName, false, true, true, Zone.DEFAULT_SOUND));
    }

    public static void createZone(ServerPlayer player, String name, BlockPos pos1, BlockPos pos2) {
        createZone(player, name, pos1, pos2, false, true, true, Zone.DEFAULT_SOUND);
    }

    public static Zone createZone(ServerPlayer player, String name, BlockPos pos1, BlockPos pos2,
                                  boolean repeat, boolean fullEffects, boolean playSound, String soundId) {
        return createZone(player, name, pos1, pos2, repeat, fullEffects, playSound, soundId, false, 10);
    }

    public static Zone createZone(ServerPlayer player, String name, BlockPos pos1, BlockPos pos2,
                                  boolean repeat, boolean fullEffects, boolean playSound, String soundId,
                                  boolean soundRepeat, int soundInterval) {
        return createZone(player, name, pos1, pos2, repeat, fullEffects, playSound, soundId,
                soundRepeat, soundInterval, List.of(new ZoneSound(soundId, 0)));
    }

    public static Zone createZone(ServerPlayer player, String name, BlockPos pos1, BlockPos pos2,
                                  boolean repeat, boolean fullEffects, boolean playSound, String soundId,
                                  boolean soundRepeat, int soundInterval, List<ZoneSound> cues) {
        if (!checkRegionSize(player, pos1, pos2)) {
            return null;
        }
        String clean = sanitizeName(name);
        if (clean.isEmpty()) {
            clean = suggestName(player, pos1, pos2);
        }
        String dimension = Zone.dimensionId(player.level());
        ZoneData data = ZoneData.get(player.server);
        Zone zone = new Zone(UUID.randomUUID(), clean, dimension, player.getUUID(),
                pos1, pos2, System.currentTimeMillis(), repeat, fullEffects, playSound,
                sanitizeSound(soundId), soundRepeat, soundInterval, sanitizeCues(cues));
        data.add(zone);
        clearCorners(player);
        ModNetwork.sendSelection(player, null, null);
        Session session = SESSIONS.get(player.getUUID());
        if (session != null) {
            session.currentZone = null;
        }
        sendRegions(player);
        player.displayClientMessage(Component.translatable("areatitle.message.zone_created", zone.name()), false);
        return zone;
    }

    /** Handles both creation (empty id) and editing an existing owned region. */
    public static void saveZone(ServerPlayer player, SaveZonePacket packet) {
        ZoneData data = ZoneData.get(player.server);
        UUID id = parseUuid(packet.zoneId());
        if (id == null) {
            BlockPos pos1 = getCorner1(player);
            BlockPos pos2 = getCorner2(player);
            if (pos1 == null || pos2 == null) {
                player.displayClientMessage(Component.translatable("areatitle.message.need_both_corners"), true);
                return;
            }
            createZone(player, packet.name(), pos1, pos2, packet.repeat(), packet.fullEffects(),
                    packet.playSound(), packet.soundId(), packet.soundRepeat(), packet.soundInterval(),
                    packet.sounds());
            return;
        }
        Zone zone = data.get(id);
        if (zone == null) {
            player.displayClientMessage(Component.translatable("areatitle.message.zone_missing"), true);
            return;
        }
        if (!zone.owner().equals(player.getUUID()) && !player.hasPermissions(2)) {
            player.displayClientMessage(Component.translatable("areatitle.message.not_owner"), true);
            return;
        }
        String clean = sanitizeName(packet.name());
        if (!clean.isEmpty()) {
            zone.setName(clean);
        }
        zone.setRepeat(packet.repeat());
        zone.setFullEffects(packet.fullEffects());
        zone.setPlaySound(packet.playSound());
        zone.setSoundRepeat(packet.soundRepeat());
        zone.setSoundInterval(packet.soundInterval());
        if (!packet.sounds().isEmpty()) {
            zone.setSounds(sanitizeCues(packet.sounds()));
        } else if (!packet.soundId().isBlank()) {
            zone.setSoundId(sanitizeSound(packet.soundId()));
        }
        data.touch();
        sendRegions(player);
        player.displayClientMessage(Component.translatable("areatitle.message.zone_updated", zone.name()), false);
    }

    /** Deletes a region by id, checking ownership (or permission level 2). */
    public static void deleteZoneById(ServerPlayer player, String rawId) {
        UUID id = parseUuid(rawId);
        if (id == null) {
            return;
        }
        Zone zone = ZoneData.get(player.server).get(id);
        if (zone == null) {
            player.displayClientMessage(Component.translatable("areatitle.message.zone_missing"), true);
            return;
        }
        if (!zone.owner().equals(player.getUUID()) && !player.hasPermissions(2)) {
            player.displayClientMessage(Component.translatable("areatitle.message.not_owner"), true);
            return;
        }
        if (deleteZone(player, zone)) {
            player.displayClientMessage(Component.translatable("areatitle.message.zone_deleted"), false);
        }
    }

    private static UUID parseUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static String sanitizeName(String raw) {
        String name = raw == null ? "" : raw.replace("\u00a7", "").trim();
        if (name.length() > 48) {
            name = name.substring(0, 48);
        }
        return name;
    }

    private static List<ZoneSound> sanitizeCues(List<ZoneSound> raw) {
        List<ZoneSound> out = new ArrayList<>();
        if (raw != null) {
            int maxDelay = Config.MAX_SOUND_DELAY_SECONDS.get();
            for (ZoneSound cue : raw) {
                if (cue != null && out.size() < 16) {
                    out.add(new ZoneSound(sanitizeSound(cue.soundId()),
                            Math.max(0, Math.min(maxDelay, cue.delaySeconds()))));
                }
            }
        }
        if (out.isEmpty()) {
            out.add(new ZoneSound(Zone.DEFAULT_SOUND, 0));
        }
        return out;
    }

    private static String sanitizeSound(String raw) {
        if (raw == null || raw.isBlank()) {
            return Zone.DEFAULT_SOUND;
        }
        String value = raw.trim();
        // Players often paste a file name such as "discovery.ogg"; the sound
        // registry key itself never carries the extension.
        if (value.toLowerCase(java.util.Locale.ROOT).endsWith(".ogg")) {
            value = value.substring(0, value.length() - 4);
        }
        ResourceLocation id = ResourceLocation.tryParse(value);
        return id == null ? Zone.DEFAULT_SOUND : id.toString();
    }

    private static boolean checkRegionSize(ServerPlayer player, BlockPos pos1, BlockPos pos2) {
        int max = Config.MAX_REGION_SIZE.get();
        int dx = Math.abs(pos1.getX() - pos2.getX()) + 1;
        int dz = Math.abs(pos1.getZ() - pos2.getZ()) + 1;
        if (dx > max || dz > max) {
            player.displayClientMessage(
                    Component.translatable("areatitle.message.region_too_big", max), true);
            return false;
        }
        return true;
    }

    public static boolean deleteZone(ServerPlayer player, Zone zone) {
        ZoneData data = ZoneData.get(player.server);
        if (!data.remove(zone.id())) {
            return false;
        }
        Session session = SESSIONS.get(player.getUUID());
        if (session != null && zone.id().equals(session.currentZone)) {
            session.currentZone = null;
        }
        sendRegions(player);
        return true;
    }

    public static boolean renameZone(ServerPlayer player, Zone zone, String name) {
        if (!ZoneData.get(player.server).rename(zone.id(), name)) {
            return false;
        }
        sendRegions(player);
        return true;
    }

    public static List<Zone> zones(ServerPlayer player) {
        return ZoneData.get(player.server).inDimension(Zone.dimensionId(player.level()));
    }

    public static Zone zoneAt(ServerPlayer player) {
        return ZoneData.get(player.server).findInnermost(Zone.dimensionId(player.level()),
                player.getX(), player.getY(), player.getZ());
    }

    // ------------------------------------------------------------- visit flags

    private static boolean isVisited(ServerPlayer player, String key, String value) {
        ListTag list = player.getPersistentData().getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            if (list.getString(i).equals(value)) {
                return true;
            }
        }
        return false;
    }

    private static void markVisited(ServerPlayer player, String key, String value) {
        CompoundTag data = player.getPersistentData();
        ListTag list = data.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            if (list.getString(i).equals(value)) {
                return;
            }
        }
        list.add(StringTag.valueOf(value));
        data.put(key, list);
    }

    private static final class Session {
        private String dimension;
        private UUID currentZone;
        private ResourceKey<Biome> lastBiome;
        private final Deque<PendingTitle> queue = new ArrayDeque<>();
        private final Map<UUID, Long> zoneSoundAt = new ConcurrentHashMap<>();
        private long nextAllowedTick;
    }

    private ZoneManager() {
    }
}
