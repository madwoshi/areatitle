package com.areatitle.client;

import com.areatitle.network.ModNetwork;
import com.areatitle.network.SaveZonePacket;
import com.areatitle.network.ZoneView;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Minimal vanilla-style rename dialog that preserves the region's other settings. */
public class RenameZoneScreen extends Screen {
    private final ZoneView zone;
    private final Screen parent;
    private EditBox nameBox;
    private int left;
    private int top;

    public RenameZoneScreen(ZoneView zone, Screen parent) {
        super(Component.translatable("gui.areatitle.rename"));
        this.zone = zone;
        this.parent = parent;
    }

    @Override
    protected void init() {
        left = width / 2 - 120;
        top = 58;
        nameBox = VanillaUi.field(font, left, top + 14, 240, zone.name(), 48);
        addRenderableWidget(nameBox);
        addRenderableWidget(VanillaUi.button(left + 30, top + 54, 80, 20,
                Component.translatable("gui.areatitle.save"), b -> confirm()));
        addRenderableWidget(VanillaUi.button(left + 130, top + 54, 80, 20,
                Component.translatable("gui.cancel"), b -> onClose()));
        setInitialFocus(nameBox);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        super.render(gui, mouseX, mouseY, partialTick);
        VanillaUi.centered(gui, font, title, width / 2, 20);
        VanillaUi.label(gui, font, Component.translatable("gui.areatitle.name_label"), left, top);
        VanillaUi.muted(gui, font, Component.literal(VanillaUi.cut(zone.soundId(), 42)), left, top + 38);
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
        if (minecraft == null || nameBox == null) {
            return;
        }
        String name = nameBox.getValue().trim();
        if (name.isEmpty()) {
            return;
        }
        ModNetwork.sendSaveZone(new SaveZonePacket(zone.id().toString(), name, zone.repeat(),
                zone.fullEffects(), zone.playSound(), zone.soundId(),
                zone.soundRepeat(), zone.soundInterval(), zone.sounds()));
        if (parent instanceof ZoneManagerScreen manager) {
            manager.applyUpdate(new ZoneView(zone.id(), name, zone.dimension(), zone.min(), zone.max(),
                    zone.repeat(), zone.fullEffects(), zone.playSound(), zone.soundId(),
                    zone.soundRepeat(), zone.soundInterval(), zone.sounds()));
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
