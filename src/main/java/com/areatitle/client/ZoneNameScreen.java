package com.areatitle.client;

import com.areatitle.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Naming dialog opened by the region wand. All persistence and validation is
 * done by the server; this screen only collects a name.
 */
public class ZoneNameScreen extends Screen {
    private final BlockPos pos1;
    private final BlockPos pos2;
    private final String dimension;
    private final String suggestedName;
    private EditBox nameBox;

    public ZoneNameScreen(BlockPos pos1, BlockPos pos2, String dimension, String suggestedName) {
        super(Component.translatable("gui.areatitle.name_zone"));
        this.pos1 = pos1;
        this.pos2 = pos2;
        this.dimension = dimension;
        this.suggestedName = suggestedName;
    }

    @Override
    protected void init() {
        int centerY = height / 2;
        nameBox = new EditBox(font, width / 2 - 110, centerY - 12, 220, 20,
                Component.translatable("gui.areatitle.name_field"));
        nameBox.setMaxLength(48);
        nameBox.setValue(suggestedName);
        addRenderableWidget(nameBox);

        addRenderableWidget(Button.builder(Component.translatable("gui.areatitle.confirm"), button -> confirm())
                .bounds(width / 2 - 110, centerY + 22, 105, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(width / 2 + 5, centerY + 22, 105, 20).build());
        setInitialFocus(nameBox);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        gui.drawCenteredString(font, title, width / 2, height / 2 - 70, 0xFFFFFF);
        gui.drawCenteredString(font, Component.translatable("gui.areatitle.name_hint"),
                width / 2, height / 2 - 56, 0xA8A8A8);
        gui.drawCenteredString(font, dimension, width / 2, height / 2 - 42, 0x8FD8FF);
        String corners = "(" + pos1.toShortString() + ")  ->  (" + pos2.toShortString() + ")";
        gui.drawCenteredString(font, corners, width / 2, height / 2 - 28, 0x8FD8FF);
        super.render(gui, mouseX, mouseY, partialTick);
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
        ModNetwork.sendNameToServer(name);
        minecraft.setScreen(null);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
