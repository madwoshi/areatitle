package com.areatitle;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Gameplay options live in config/areatitle-common.toml.
 * Client presentation options live in config/areatitle-client.toml.
 */
public final class Config {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;

    // ---- common / gameplay ----
    public static final ForgeConfigSpec.BooleanValue PLAY_SOUND;
    public static final ForgeConfigSpec.DoubleValue SOUND_VOLUME;
    public static final ForgeConfigSpec.BooleanValue ANNOUNCE_BIOMES;
    public static final ForgeConfigSpec.BooleanValue ANNOUNCE_DIMENSIONS;
    public static final ForgeConfigSpec.BooleanValue ANNOUNCE_ZONES;
    public static final ForgeConfigSpec.BooleanValue REPEAT_ZONE_TITLES;
    public static final ForgeConfigSpec.IntValue TITLE_COOLDOWN_TICKS;
    public static final ForgeConfigSpec.IntValue MAX_REGION_SIZE;

    // ---- client presentation ----
    public static final ForgeConfigSpec.DoubleValue TITLE_SCALE;
    public static final ForgeConfigSpec.DoubleValue TITLE_Y_OFFSET;
    public static final ForgeConfigSpec.IntValue TITLE_DURATION_TICKS;
    public static final ForgeConfigSpec.IntValue FADE_OUT_TICKS;
    public static final ForgeConfigSpec.BooleanValue ENDFIELD_MAIN_FONT;
    public static final ForgeConfigSpec.BooleanValue SHOW_CODE_LINE;
    public static final ForgeConfigSpec.BooleanValue SHOW_SHADOW;
    public static final ForgeConfigSpec.BooleanValue SHOW_ZONE_BOUNDS;
    public static final ForgeConfigSpec.BooleanValue MUTE_SOUND;
    public static final ForgeConfigSpec.IntValue MAX_CUSTOM_IMAGE_SIZE;
    public static final ForgeConfigSpec.IntValue MAX_SOUND_DELAY_SECONDS;

    static {
        ForgeConfigSpec.Builder common = new ForgeConfigSpec.Builder();
        common.comment("Gameplay / announcement settings. These are shared by all players in single player and by the server in multiplayer.").push("general");

        PLAY_SOUND = common
                .comment("Play the discovery sound when a title card appears.")
                .define("playSound", true);
        SOUND_VOLUME = common
                .comment("Discovery sound volume, 0.0 - 1.0.")
                .defineInRange("soundVolume", 0.8D, 0.0D, 1.0D);
        ANNOUNCE_BIOMES = common
                .comment("Show a title the first time a player enters a biome.")
                .define("announceBiomes", true);
        ANNOUNCE_DIMENSIONS = common
                .comment("Show a title the first time a player enters a dimension.")
                .define("announceDimensions", true);
        ANNOUNCE_ZONES = common
                .comment("Show a title when a player enters a 3D region made with the Region Wand.")
                .define("announceZones", true);
        REPEAT_ZONE_TITLES = common
                .comment("Global fallback for region repeat mode. Individual regions can override this in their editor.")
                .define("repeatZoneTitles", false);
        MAX_REGION_SIZE = common
                .comment("Maximum horizontal region size in blocks (X and Z each). 64 means a 64x64 footprint.")
                .defineInRange("maxRegionSize", 64, 1, 1024);
        TITLE_COOLDOWN_TICKS = common
                .comment("Minimum ticks between two title cards for the same player (20 ticks = 1 second).")
                .defineInRange("titleCooldownTicks", 60, 0, 1200);
        MAX_SOUND_DELAY_SECONDS = common
                .comment("Maximum delay, in seconds, before a region sound is played after entering. Default 30.")
                .defineInRange("maxSoundDelaySeconds", 30, 1, 300);

        common.pop();
        COMMON_SPEC = common.build();

        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        client.comment("Client-side look and feel. These values are not sent to servers.").push("presentation");

        TITLE_SCALE = client
                .comment("Overall scale of the title card (relative to screen width).")
                .defineInRange("titleScale", 1.0D, 0.5D, 2.0D);
        TITLE_Y_OFFSET = client
                .comment("Vertical offset in GUI pixels. Positive values move the card down.")
                .defineInRange("titleYOffset", 0.0D, -200.0D, 300.0D);
        TITLE_DURATION_TICKS = client
                .comment("How long the card stays fully visible, in ticks.")
                .defineInRange("titleDurationTicks", 100, 20, 600);
        FADE_OUT_TICKS = client
                .comment("Fade-out time in ticks.")
                .defineInRange("fadeOutTicks", 16, 0, 80);
        ENDFIELD_MAIN_FONT = client
                .comment("Use the angular Endfield display font for Latin-only main titles. Chinese titles always use Noto Sans Hans Black.")
                .define("endfieldMainFont", false);
        SHOW_CODE_LINE = client
                .comment("Show the small coded line under the title.")
                .define("showCodeLine", true);
        SHOW_SHADOW = client
                .comment("Draw the soft shadow behind the main title.")
                .define("showShadow", true);
        SHOW_ZONE_BOUNDS = client
                .comment("Draw the wireframe of the region you are currently inside.")
                .define("showZoneBounds", true);
        MUTE_SOUND = client
                .comment("Personal mute for the discovery sound. The server-side playSound option is separate.")
                .define("muteSound", false);
        MAX_CUSTOM_IMAGE_SIZE = client
                .comment("Maximum width and height of a player-uploaded title PNG, in pixels.")
                .defineInRange("maxCustomImageSize", 128, 16, 1024);
        client.pop();
        CLIENT_SPEC = client.build();
    }

    private Config() {
    }
}
