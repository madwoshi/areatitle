package com.areatitle.client;

import com.areatitle.network.DeleteZonePacket;
import com.areatitle.network.ModNetwork;
import com.areatitle.network.ZoneView;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Native-style list of the regions owned by the current player.
 */
public class ZoneManagerScreen extends Screen {
    private static final int ROW_HEIGHT = 26;
    private static final int VISIBLE = 8;

    private final List<ZoneView> zones;
    private int scroll;
    private int left;
    private int listTop;

    public ZoneManagerScreen(List<ZoneView> zones) {
        super(Component.translatable("gui.areatitle.manager"));
        this.zones = new ArrayList<>(zones);
    }

    @Override
    protected void init() {
        left = width / 2 - 200;
        listTop = 52;
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        int rows = Math.min(VISIBLE, Math.max(0, zones.size() - scroll));
        for (int i = 0; i < rows; i++) {
            int index = scroll + i;
            ZoneView zone = zones.get(index);
            int y = listTop + i * ROW_HEIGHT;
            addRenderableWidget(VanillaUi.button(left + 246, y + 3, 46, 20,
                    Component.translatable("gui.areatitle.edit"), b -> edit(zone)));
            addRenderableWidget(VanillaUi.button(left + 296, y + 3, 46, 20,
                    Component.translatable("gui.areatitle.rename"), b -> rename(zone)));
            addRenderableWidget(VanillaUi.button(left + 346, y + 3, 46, 20,
                    Component.translatable("gui.areatitle.delete"), b -> delete(zone)));
        }

        int footer = listTop + VISIBLE * ROW_HEIGHT + 8;
        addRenderableWidget(VanillaUi.button(left, footer, 60, 20, Component.literal("↑"), b -> {
            scroll = Math.max(0, scroll - VISIBLE);
            rebuild();
        }));
        addRenderableWidget(VanillaUi.button(left + 66, footer, 60, 20, Component.literal("↓"), b -> {
            scroll = Math.min(Math.max(0, zones.size() - VISIBLE), scroll + VISIBLE);
            rebuild();
        }));
        addRenderableWidget(VanillaUi.button(left + 274, footer, 126, 20,
                Component.translatable("gui.areatitle.layout"), b -> openLayout()));
        addRenderableWidget(VanillaUi.button(left + 150, footer, 70, 20,
                Component.translatable("gui.done"), b -> onClose()));
    }

    private void openLayout() {
        if (minecraft != null) {
            minecraft.setScreen(new LayoutEditorScreen(this));
        }
    }

    private void edit(ZoneView zone) {
        if (minecraft == null) {
            return;
        }
        minecraft.setScreen(new ZoneEditScreen(zone.min(), zone.max(), zone.dimension(), zone.name(),
                zone.id().toString(), zone.repeat(), zone.fullEffects(), zone.playSound(), zone.soundId(),
                zone.soundRepeat(), zone.soundInterval(), zone.sounds(), this));
    }

    private void rename(ZoneView zone) {
        if (minecraft != null) {
            minecraft.setScreen(new RenameZoneScreen(zone, this));
        }
    }

    private void delete(ZoneView zone) {
        ModNetwork.sendDeleteZone(zone.id().toString());
        zones.remove(zone);
        scroll = Math.min(scroll, Math.max(0, zones.size() - VISIBLE));
        rebuild();
    }

    void applyUpdate(ZoneView updated) {
        for (int i = 0; i < zones.size(); i++) {
            if (zones.get(i).id().equals(updated.id())) {
                zones.set(i, updated);
                rebuild();
                return;
            }
        }
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        super.render(gui, mouseX, mouseY, partialTick);
        VanillaUi.centered(gui, font, title, width / 2, 20);

        if (zones.isEmpty()) {
            VanillaUi.centered(gui, font, Component.translatable("gui.areatitle.manager_empty"),
                    width / 2, listTop + 30);
            return;
        }

        int rows = Math.min(VISIBLE, Math.max(0, zones.size() - scroll));
        for (int i = 0; i < rows; i++) {
            ZoneView zone = zones.get(scroll + i);
            int y = listTop + i * ROW_HEIGHT;
            VanillaUi.label(gui, font, Component.literal(VanillaUi.cut(zone.name(), 26)), left, y + 2);
            String flags = (zone.repeat() ? "REPEAT" : "ONCE")
                    + (zone.fullEffects() ? " / FULL" : " / PLAIN")
                    + (zone.playSound() ? " / SOUND" : " / MUTE")
                    + (zone.soundRepeat() ? " / RAPID" : " / " + zone.soundInterval() + "s");
            VanillaUi.muted(gui, font, Component.literal(VanillaUi.cut(
                    zone.dimension() + "  " + flags, 48)), left, y + 13);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int max = Math.max(0, zones.size() - VISIBLE);
        int next = Math.max(0, Math.min(max, scroll + (delta < 0 ? 1 : -1)));
        if (next != scroll) {
            scroll = next;
            rebuild();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
