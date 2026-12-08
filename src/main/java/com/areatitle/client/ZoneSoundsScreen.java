package com.areatitle.client;

import com.areatitle.Config;
import com.areatitle.zone.ZoneSound;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Native-style list of sounds for one region. Each row has its own delay.
 */
public class ZoneSoundsScreen extends Screen {
    private static final int ROW_HEIGHT = 26;
    private static final int VISIBLE = 8;

    private final Screen parent;
    private final Consumer<List<ZoneSound>> onDone;
    private final List<ZoneSound> sounds = new ArrayList<>();
    private final List<EditBox> delayBoxes = new ArrayList<>();

    private int left;
    private int listTop;
    private int scroll;

    public ZoneSoundsScreen(List<ZoneSound> initial, Screen parent, Consumer<List<ZoneSound>> onDone) {
        super(Component.translatable("gui.areatitle.sound_list"));
        this.parent = parent;
        this.onDone = onDone;
        if (initial != null) {
            this.sounds.addAll(initial);
        }
        if (this.sounds.isEmpty()) {
            this.sounds.add(new ZoneSound("areatitle:discovery", 0));
        }
    }

    @Override
    protected void init() {
        left = width / 2 - 200;
        listTop = 54;
        rebuild();
    }

    private int maxDelay() {
        try {
            return Config.MAX_SOUND_DELAY_SECONDS.get();
        } catch (RuntimeException ignored) {
            return 30;
        }
    }

    private void rebuild() {
        clearWidgets();
        delayBoxes.clear();
        int maxDelay = maxDelay();
        int rows = Math.min(VISIBLE, Math.max(0, sounds.size() - scroll));
        for (int i = 0; i < rows; i++) {
            int index = scroll + i;
            int y = listTop + i * ROW_HEIGHT;
            ZoneSound cue = sounds.get(index);
            addRenderableWidget(VanillaUi.button(left, y + 2, 220, 20,
                    Component.literal(VanillaUi.cut(SoundCatalog.shortName(cue.soundId()), 32)),
                    b -> pickFor(index)));

            EditBox delay = VanillaUi.field(font, left + 228, y + 2, 46,
                    Integer.toString(Math.min(maxDelay, cue.delaySeconds())), 3);
            delay.setFilter(value -> value.isEmpty() || value.matches("\\d{1,3}"));
            addRenderableWidget(delay);
            delayBoxes.add(delay);

            addRenderableWidget(VanillaUi.button(left + 280, y + 2, 46, 20,
                    Component.translatable("gui.areatitle.delete"), b -> remove(index)));
        }

        int footer = listTop + VISIBLE * ROW_HEIGHT + 8;
        addRenderableWidget(VanillaUi.button(left, footer, 56, 20, Component.literal("↑"), b -> page(-1)));
        addRenderableWidget(VanillaUi.button(left + 62, footer, 56, 20, Component.literal("↓"), b -> page(1)));
        addRenderableWidget(VanillaUi.button(left + 130, footer, 120, 20,
                Component.translatable("gui.areatitle.add_sound"), b -> addSound()));
        addRenderableWidget(VanillaUi.button(left + 256, footer, 70, 20,
                Component.translatable("gui.done"), b -> done()));
        addRenderableWidget(VanillaUi.button(left + 332, footer, 68, 20,
                Component.translatable("gui.cancel"), b -> onClose()));
    }

    private void page(int delta) {
        int max = Math.max(0, sounds.size() - VISIBLE);
        scroll = Math.max(0, Math.min(max, scroll + delta * VISIBLE));
        rebuild();
    }

    private void addSound() {
        if (sounds.size() >= 16) {
            return;
        }
        sounds.add(new ZoneSound("areatitle:discovery", 0));
        scroll = Math.max(0, sounds.size() - VISIBLE);
        rebuild();
    }

    private void remove(int index) {
        if (index < 0 || index >= sounds.size()) {
            return;
        }
        readDelays();
        sounds.remove(index);
        if (sounds.isEmpty()) {
            sounds.add(new ZoneSound("areatitle:discovery", 0));
        }
        scroll = Math.min(scroll, Math.max(0, sounds.size() - VISIBLE));
        rebuild();
    }

    private void readDelays() {
        int max = maxDelay();
        for (int i = 0; i < delayBoxes.size(); i++) {
            int index = scroll + i;
            if (index >= sounds.size()) {
                break;
            }
            int delay;
            try {
                delay = Integer.parseInt(delayBoxes.get(i).getValue().trim());
            } catch (NumberFormatException ignored) {
                delay = sounds.get(index).delaySeconds();
            }
            sounds.set(index, new ZoneSound(sounds.get(index).soundId(), Math.max(0, Math.min(max, delay))));
        }
    }

    private void pickFor(int index) {
        if (index < 0 || index >= sounds.size() || minecraft == null) {
            return;
        }
        String current = sounds.get(index).soundId();
        minecraft.setScreen(new SoundPickerScreen(current, picked -> {
            if (index < sounds.size()) {
                sounds.set(index, new ZoneSound(picked, sounds.get(index).delaySeconds()));
            }
            rebuild();
        }, this));
    }

    private void done() {
        readDelays();
        onDone.accept(new ArrayList<>(sounds));
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        super.render(gui, mouseX, mouseY, partialTick);
        VanillaUi.centered(gui, font, title, width / 2, 20);
        VanillaUi.muted(gui, font, Component.translatable("gui.areatitle.delay_seconds"), left + 228, listTop - 12);
        VanillaUi.muted(gui, font, Component.literal("SEC"), left + 280, listTop - 12);
        VanillaUi.muted(gui, font, Component.translatable("gui.areatitle.delay_hint", maxDelay()),
                left, listTop + VISIBLE * ROW_HEIGHT + 34);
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
