package com.areatitle.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * Small helpers that keep every screen on the vanilla look:
 * default background, vanilla buttons and bordered edit boxes.
 */
public final class VanillaUi {
    public static final int TEXT = 0xFFFFFF;
    public static final int MUTED = 0xA0A0A0;

    public static Button button(int x, int y, int w, int h, Component label, Button.OnPress press) {
        return Button.builder(label, press).bounds(x, y, w, h).build();
    }

    public static EditBox field(Font font, int x, int y, int w, String value, int maxLength) {
        EditBox box = new EditBox(font, x, y, w, 20, Component.empty());
        box.setMaxLength(maxLength);
        box.setValue(value == null ? "" : value);
        return box;
    }

    public static void label(GuiGraphics gui, Font font, Component text, int x, int y) {
        gui.drawString(font, text, x, y, TEXT, true);
    }

    public static void muted(GuiGraphics gui, Font font, Component text, int x, int y) {
        gui.drawString(font, text, x, y, MUTED, true);
    }

    public static void centered(GuiGraphics gui, Font font, Component text, int centerX, int y) {
        gui.drawCenteredString(font, text, centerX, y, TEXT);
    }

    public static String cut(String text, int max) {
        if (text == null) {
            return "";
        }
        if (text.length() <= max) {
            return text;
        }
        return text.substring(0, Math.max(0, max - 1)) + "…";
    }

    private VanillaUi() {
    }
}
