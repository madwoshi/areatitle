package com.areatitle.client;

import com.areatitle.zone.Zone;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Native-style sound browser. Search by id, page with the arrow buttons.
 */
public class SoundPickerScreen extends Screen {
    private static final int ROW_HEIGHT = 20;
    private static final int VISIBLE = 9;

    private final String initial;
    private final Consumer<String> onPick;
    private final Screen parent;

    private EditBox searchBox;
    private String selected;
    private String notice = "";
    private final List<Button> rows = new ArrayList<>();
    private final List<String> filtered = new ArrayList<>();
    private int scroll;
    private int left;
    private int searchY;
    private int listTop;

    public SoundPickerScreen(String initial, Consumer<String> onPick, Screen parent) {
        super(Component.translatable("gui.areatitle.sound_library"));
        this.initial = initial == null || initial.isBlank() ? Zone.DEFAULT_SOUND : initial;
        this.selected = this.initial;
        this.onPick = onPick;
        this.parent = parent;
        this.notice = SoundCatalog.isPlayable(this.selected)
                ? "" : Component.translatable("gui.areatitle.sound_fallback").getString();
    }

    @Override
    protected void init() {
        left = width / 2 - 180;
        searchY = 44;
        listTop = 70;

        searchBox = VanillaUi.field(font, left, searchY, 360, "", 96);
        searchBox.setResponder(value -> {
            scroll = 0;
            rebuildRows();
        });
        searchBox.setHint(Component.translatable("gui.areatitle.search_sound"));
        addRenderableWidget(searchBox);

        addRenderableWidget(VanillaUi.button(left, listTop + VISIBLE * ROW_HEIGHT + 8, 56, 20,
                Component.literal("↑"), b -> page(-1)));
        addRenderableWidget(VanillaUi.button(left + 62, listTop + VISIBLE * ROW_HEIGHT + 8, 56, 20,
                Component.literal("↓"), b -> page(1)));
        addRenderableWidget(VanillaUi.button(left + 180, listTop + VISIBLE * ROW_HEIGHT + 8, 80, 20,
                Component.translatable("gui.areatitle.use_sound"), b -> useSelected()));
        addRenderableWidget(VanillaUi.button(left + 264, listTop + VISIBLE * ROW_HEIGHT + 8, 96, 20,
                Component.translatable("gui.areatitle.use_default"), b -> {
                    selected = Zone.DEFAULT_SOUND;
                    notice = "";
                    rebuildRows();
                }));
        addRenderableWidget(VanillaUi.button(left + 130, listTop + VISIBLE * ROW_HEIGHT + 34, 100, 20,
                Component.translatable("gui.cancel"), b -> onClose()));

        rebuildRows();
    }

    private void page(int delta) {
        int max = Math.max(0, filtered.size() - VISIBLE);
        scroll = Math.max(0, Math.min(max, scroll + delta * VISIBLE));
        rebuildRows();
    }

    private void rebuildRows() {
        for (Button row : rows) {
            removeWidget(row);
        }
        rows.clear();
        filtered.clear();
        String query = searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        for (String id : SoundCatalog.all()) {
            if (query.isEmpty() || id.toLowerCase(Locale.ROOT).contains(query)) {
                filtered.add(id);
            }
        }
        if (filtered.isEmpty()) {
            return;
        }
        int max = Math.max(0, filtered.size() - VISIBLE);
        scroll = Math.max(0, Math.min(max, scroll));
        int count = Math.min(VISIBLE, filtered.size() - scroll);
        for (int i = 0; i < count; i++) {
            String id = filtered.get(scroll + i);
            String label = (id.equals(selected) ? "> " : "  ") + id;
            Button row = VanillaUi.button(left, listTop + i * ROW_HEIGHT, 360, 19,
                    Component.literal(VanillaUi.cut(label, 52)), b -> pick(id));
            rows.add(addRenderableWidget(row));
        }
    }

    private void pick(String id) {
        selected = id;
        notice = SoundCatalog.isPlayable(id)
                ? "" : Component.translatable("gui.areatitle.sound_fallback").getString();
        SoundCatalog.preview(id, 0.8F);
        rebuildRows();
    }

    private void useSelected() {
        if (selected == null || selected.isBlank()) {
            selected = Zone.DEFAULT_SOUND;
        }
        onPick.accept(selected);
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        super.render(gui, mouseX, mouseY, partialTick);
        VanillaUi.centered(gui, font, title, width / 2, 20);
        VanillaUi.muted(gui, font, Component.translatable("gui.areatitle.search_sound"), left, searchY - 12);

        if (filtered.isEmpty()) {
            VanillaUi.centered(gui, font, Component.translatable("gui.areatitle.no_sound_match"),
                    width / 2, listTop + 30);
        } else {
            VanillaUi.muted(gui, font, Component.literal("SELECTED  " + VanillaUi.cut(selected, 44)
                    + (notice.isEmpty() ? "" : "  /  " + notice)), left, listTop - 12);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        page(delta < 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            useSelected();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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
