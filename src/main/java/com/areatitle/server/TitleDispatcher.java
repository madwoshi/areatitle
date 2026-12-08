package com.areatitle.server;

import com.areatitle.Config;
import com.areatitle.network.ModNetwork;
import com.areatitle.network.TitlePacket;
import com.areatitle.title.PendingTitle;
import com.areatitle.zone.Zone;
import com.areatitle.zone.ZoneSound;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TitleDispatcher {
    public static final int DIMENSION_ACCENT = 0xE8C36A;
    public static final int BIOME_ACCENT = 0x7FE3A0;
    public static final int ZONE_ACCENT = 0x8FD8FF;
    public static final String SOUND = "areatitle:discovery";

    private static final String ALPHA = "ABCDEFGHJKLMNPQRSTUVWXYZ";

    public static PendingTitle dimension(ServerPlayer player) {
        ResourceKey<Level> key = player.level().dimension();
        Component title = dimensionComponent(key);
        return new PendingTitle(
                "dimension:" + key.location(),
                "areatitle.kicker.dimension",
                title,
                "areatitle.subtitle.dimension",
                codeFor(key.location().getPath()),
                DIMENSION_ACCENT,
                0.78F,
                false,
                SOUND,
                Config.PLAY_SOUND.get());
    }

    public static PendingTitle biome(ServerPlayer player, Holder<Biome> biome) {
        ResourceKey<Biome> key = biome.unwrapKey().orElse(null);
        String id = key == null ? "unknown" : key.location().toString();
        Component title = biomeComponent(biome);
        return new PendingTitle(
                "biome:" + id,
                "areatitle.kicker.biome",
                title,
                "areatitle.subtitle.biome",
                codeFor(key == null ? id : key.location().getPath()),
                BIOME_ACCENT,
                0.88F,
                true,
                SOUND,
                false);
    }

    public static PendingTitle zone(Zone zone) {
        return zone(zone, Config.PLAY_SOUND.get() && zone.playSound());
    }

    public static PendingTitle zone(Zone zone, boolean playSound) {
        Component title = Component.literal(zone.name());
        int maxDelay = com.areatitle.Config.MAX_SOUND_DELAY_SECONDS.get();
        List<ZoneSound> cues = new ArrayList<>();
        for (ZoneSound cue : zone.sounds()) {
            cues.add(new ZoneSound(cue.soundId(), Math.min(cue.delaySeconds(), maxDelay)));
        }
        return new PendingTitle(
                "zone:" + zone.id(),
                "areatitle.kicker.zone",
                title,
                "areatitle.subtitle.zone",
                codeFor(zone.name()),
                ZONE_ACCENT,
                0.96F,
                !zone.fullEffects(),
                zone.soundId(),
                playSound,
                cues);
    }

    public static Component biomeComponent(Holder<Biome> biome) {
        ResourceKey<Biome> key = biome.unwrapKey().orElse(null);
        if (key == null) {
            return Component.literal("Biome");
        }
        ResourceLocation location = key.location();
        return Component.translatableWithFallback(
                "biome." + location.getNamespace() + "." + location.getPath(),
                prettify(location.getPath()));
    }

    public static Component dimensionComponent(ResourceKey<Level> key) {
        ResourceLocation location = key.location();
        return Component.translatableWithFallback(
                "areatitle.dimension." + location.getNamespace() + "." + location.getPath(),
                prettify(location.getPath()));
    }

    public static void sendNow(ServerPlayer player, PendingTitle pending) {
        float volume = Config.SOUND_VOLUME.get().floatValue() * 0.95F;
        ModNetwork.sendTitle(player, new TitlePacket(
                pending.kickerKey(),
                pending.title(),
                pending.subtitleKey(),
                pending.code(),
                pending.accent(),
                pending.soundId(),
                volume,
                pending.pitch(),
                pending.playSound() && !pending.plain(),
                pending.plain(),
                pending.sounds()));
    }

    public static boolean preview(ServerPlayer player, String kind) {
        PendingTitle pending;
        switch (kind.toLowerCase(Locale.ROOT)) {
            case "dimension", "dim" -> pending = dimension(player);
            case "biome" -> pending = biome(player, player.serverLevel().getBiome(player.blockPosition()));
            case "region", "zone" -> {
                BlockPos p = player.blockPosition();
                Zone sample = new Zone(java.util.UUID.randomUUID(),
                        Component.translatableWithFallback("areatitle.command.preview_region", "Preview Region").getString(),
                        Zone.dimensionId(player.level()), player.getUUID(),
                        p.offset(-6, -3, -6), p.offset(6, 3, 6), System.currentTimeMillis());
                pending = zone(sample);
            }
            default -> {
                return false;
            }
        }
        sendNow(player, pending);
        return true;
    }

    public static String codeFor(String text) {
        if (text == null) {
            return "";
        }
        String clean = text.trim();
        if (clean.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (String token : clean.split("\\s+")) {
            String ascii = token.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
            if (out.length() > 0) {
                out.append("  ");
            }
            if (!ascii.isEmpty()) {
                out.append(ascii.length() > 12 ? ascii.substring(0, 12) : ascii);
            } else {
                int hash = token.hashCode();
                out.append(ALPHA.charAt(Math.floorMod(hash, ALPHA.length())))
                        .append(ALPHA.charAt(Math.floorMod(hash / 7, ALPHA.length())))
                        .append(ALPHA.charAt(Math.floorMod(hash / 53, ALPHA.length())))
                        .append(ALPHA.charAt(Math.floorMod(hash / 389, ALPHA.length())))
                        .append(' ')
                        .append(String.format(Locale.ROOT, "%03d", Math.floorMod(hash, 1000)));
            }
            if (out.length() >= 48) {
                break;
            }
        }
        return out.toString();
    }

    public static String prettify(String path) {
        String s = path;
        int slash = s.lastIndexOf('/');
        if (slash >= 0) {
            s = s.substring(slash + 1);
        }
        s = s.replace('_', ' ').replace('.', ' ').trim();
        if (s.isEmpty()) {
            return "Unknown";
        }
        StringBuilder out = new StringBuilder(s.length());
        boolean upper = true;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ' ') {
                out.append(c);
                upper = true;
            } else if (upper) {
                out.append(Character.toUpperCase(c));
                upper = false;
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private TitleDispatcher() {
    }
}
