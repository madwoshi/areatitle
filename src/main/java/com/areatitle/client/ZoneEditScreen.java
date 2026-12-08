package com.areatitle.client;

import com.areatitle.network.ModNetwork;
import com.areatitle.network.SaveZonePacket;
import com.areatitle.network.ZoneView;
import com.areatitle.zone.ZoneSound;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Native-style editor for one region. All controls are ordinary Minecraft
 * buttons/fields on the default dimmed background.
 */
public class ZoneEditScreen extends Screen {
    private final BlockPos pos1;
    private final BlockPos pos2;
    private final String dimension;
    private final String zoneId;
    private final Screen parent;
    private final boolean editing;
    private final String suggestedName;

    private EditBox nameBox;
    private EditBox intervalBox;
    private Button repeatButton;
    private Button styleButton;
    private Button soundButton;
    private Button soundRepeatButton;
    private Button soundsButton;

    private boolean repeat;
    private boolean fullEffects;
    private boolean playSound;
    private boolean soundRepeat;
    private int soundInterval;
    private String soundId;
    private List<ZoneSound> sounds = new ArrayList<>();

    private int left;
    private int top;

    public ZoneEditScreen(BlockPos pos1, BlockPos pos2, String dimension, String suggestedName,
                          String zoneId, boolean repeat, boolean fullEffects, boolean playSound,
                          String soundId, Screen parent) {
        this(pos1, pos2, dimension, suggestedName, zoneId, repeat, fullEffects, playSound,
                soundId, false, 10, parent);
    }

    public ZoneEditScreen(BlockPos pos1, BlockPos pos2, String dimension, String suggestedName,
                          String zoneId, boolean repeat, boolean fullEffects, boolean playSound,
                          String soundId, boolean soundRepeat, int soundInterval, Screen parent) {
        this(pos1, pos2, dimension, suggestedName, zoneId, repeat, fullEffects, playSound,
                soundId, soundRepeat, soundInterval, List.of(new ZoneSound(soundId, 0)), parent);
    }

    public ZoneEditScreen(BlockPos pos1, BlockPos pos2, String dimension, String suggestedName,
                          String zoneId, boolean repeat, boolean fullEffects, boolean playSound,
                          String soundId, boolean soundRepeat, int soundInterval,
                          List<ZoneSound> sounds, Screen parent) {
        super(Component.translatable(zoneId == null || zoneId.isBlank()
                ? "gui.areatitle.create_zone" : "gui.areatitle.edit_zone"));
        this.pos1 = pos1;
        this.pos2 = pos2;
        this.dimension = dimension == null ? "" : dimension;
        this.zoneId = zoneId == null ? "" : zoneId;
        this.parent = parent;
        this.editing = !this.zoneId.isBlank();
        this.repeat = repeat;
        this.fullEffects = fullEffects;
        this.playSound = playSound;
        this.soundRepeat = soundRepeat;
        this.soundInterval = Math.max(1, Math.min(300, soundInterval));
        this.soundId = soundId == null || soundId.isBlank() ? "areatitle:discovery" : soundId;
        if (sounds != null && !sounds.isEmpty()) {
            this.sounds.addAll(sounds);
            this.soundId = this.sounds.get(0).soundId();
        } else {
            this.sounds.add(new ZoneSound(this.soundId, 0));
        }
        this.suggestedName = suggestedName == null ? "" : suggestedName;
    }

    @Override
    protected void init() {
        left = width / 2 - 170;
        top = 50;

        nameBox = VanillaUi.field(font, left, top + 12, 200, suggestedName, 48);
        addRenderableWidget(nameBox);

        repeatButton = addRenderableWidget(VanillaUi.button(left, top + 58, 108, 20,
                repeatLabel(), b -> {
                    repeat = !repeat;
                    b.setMessage(repeatLabel());
                }));
        styleButton = addRenderableWidget(VanillaUi.button(left + 114, top + 58, 108, 20,
                styleLabel(), b -> {
                    fullEffects = !fullEffects;
                    b.setMessage(styleLabel());
                }));
        soundButton = addRenderableWidget(VanillaUi.button(left + 228, top + 58, 108, 20,
                soundLabel(), b -> {
                    playSound = !playSound;
                    b.setMessage(soundLabel());
                }));

        soundsButton = addRenderableWidget(VanillaUi.button(left, top + 86, 160, 20,
                soundsLabel(), b -> openSounds()));
        addRenderableWidget(VanillaUi.button(left + 166, top + 86, 70, 20,
                Component.translatable("gui.areatitle.preview"), b -> previewSound()));

        soundRepeatButton = addRenderableWidget(VanillaUi.button(left, top + 114, 160, 20,
                soundRepeatLabel(), b -> {
                    soundRepeat = !soundRepeat;
                    b.setMessage(soundRepeatLabel());
                }));
        intervalBox = VanillaUi.field(font, left + 166, top + 114, 50,
                Integer.toString(soundInterval), 3);
        intervalBox.setFilter(value -> value.isEmpty() || value.matches("\\d{1,3}"));
        addRenderableWidget(intervalBox);

        addRenderableWidget(VanillaUi.button(left + 50, top + 154, 100, 20,
                Component.translatable(editing ? "gui.areatitle.save" : "gui.areatitle.create"),
                b -> confirm()));
        addRenderableWidget(VanillaUi.button(left + 156, top + 154, 100, 20,
                Component.translatable("gui.cancel"), b -> onClose()));

        setInitialFocus(nameBox);
    }

    private Component repeatLabel() {
        return Component.translatable(repeat ? "gui.areatitle.repeat_on" : "gui.areatitle.repeat_once");
    }

    private Component styleLabel() {
        return Component.translatable(fullEffects ? "gui.areatitle.style_full" : "gui.areatitle.style_plain");
    }

    private Component soundLabel() {
        return Component.translatable(playSound ? "gui.areatitle.sound_on" : "gui.areatitle.sound_off");
    }

    private Component soundRepeatLabel() {
        return Component.translatable(soundRepeat
                ? "gui.areatitle.sound_repeat_on" : "gui.areatitle.sound_repeat_off");
    }

    private Component soundsLabel() {
        return Component.translatable("gui.areatitle.sound_list_count", sounds.size());
    }

    private void openSounds() {
        if (minecraft == null) {
            return;
        }
        minecraft.setScreen(new ZoneSoundsScreen(sounds, this, updated -> {
            sounds = new ArrayList<>(updated);
            soundId = sounds.isEmpty() ? "areatitle:discovery" : sounds.get(0).soundId();
            if (soundsButton != null) {
                soundsButton.setMessage(soundsLabel());
            }
        }));
    }

    private void previewSound() {
        if (playSound) {
            SoundCatalog.preview(soundId, 0.9F);
        }
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        super.render(gui, mouseX, mouseY, partialTick);
        VanillaUi.centered(gui, font, title, width / 2, 20);

        VanillaUi.label(gui, font, Component.translatable("gui.areatitle.name_label"), left, top);
        String where = dimension;
        int colon = where.indexOf(':');
        if (colon >= 0) {
            where = where.substring(colon + 1);
        }
        VanillaUi.muted(gui, font, Component.literal(VanillaUi.cut(where + "  " + pos1.toShortString()
                + " -> " + pos2.toShortString(), 44)), left, top + 36);

        VanillaUi.muted(gui, font, Component.literal("SEC"), left + 220, top + 120);
        VanillaUi.muted(gui, font, Component.translatable("gui.areatitle.interval_hint"), left + 222, top + 136);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            confirm();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void confirm() {
        if (minecraft == null || minecraft.player == null || nameBox == null) {
            return;
        }
        String name = nameBox.getValue().trim();
        if (name.isEmpty()) {
            return;
        }
        int interval = soundInterval;
        if (intervalBox != null) {
            try {
                interval = Integer.parseInt(intervalBox.getValue().trim());
            } catch (NumberFormatException ignored) {
                interval = soundInterval;
            }
        }
        interval = Math.max(1, Math.min(300, interval));
        List<ZoneSound> finalSounds = new ArrayList<>(sounds);
        if (finalSounds.isEmpty()) {
            finalSounds.add(new ZoneSound(soundId, 0));
        }
        ModNetwork.sendSaveZone(new SaveZonePacket(zoneId, name, repeat, fullEffects, playSound,
                soundId, soundRepeat, interval, finalSounds));
        if (!zoneId.isBlank() && parent instanceof ZoneManagerScreen manager) {
            try {
                manager.applyUpdate(new ZoneView(UUID.fromString(zoneId), name, dimension, pos1, pos2,
                        repeat, fullEffects, playSound, soundId, soundRepeat, interval, finalSounds));
            } catch (IllegalArgumentException ignored) {
                // The server validates the id; a local preview failure is harmless.
            }
        }
        minecraft.setScreen(parent);
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
