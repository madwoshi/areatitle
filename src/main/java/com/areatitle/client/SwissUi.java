package com.areatitle.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Small Swiss-style design system for the region UI.
 *
 * A small paper-note design system: one light card floating over a dimmed
 * world, ink rules, a single red accent and gently rounded card corners.
 */
public final class SwissUi {
    public static final int PAPER = 0xFFF3F0E8;
    public static final int PAPER_ALT = 0xFFE9E4D8;
    public static final int PAPER_DARK = 0xFFDCD6C7;
    public static final int INK = 0xFF141414;
    public static final int MUTED = 0xFF6F6A5E;
    public static final int RED = 0xFFE23D28;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int YELLOW = 0xFFF3C74F;
    public static final int RULE = 0xFF141414;

    public static void background(GuiGraphics gui, int width, int height) {
        dim(gui, width, height);
    }

    public static void header(GuiGraphics gui, int width, String section, String index) {
        gui.fill(0, 0, width, 28, INK);
        gui.fill(16, 7, 22, 21, RED);
        gui.drawString(font(), section, 30, 10, WHITE, false);
        if (index != null && !index.isEmpty()) {
            gui.drawString(font(), index, width - 16 - font().width(index), 10, 0xFFB9B3A6, false);
        }
    }

    public static void label(GuiGraphics gui, String text, int x, int y) {
        gui.drawString(font(), text.toUpperCase(), x, y, MUTED, false);
    }

    /** Numbered section marker: red tag, paper-white text. */
    public static void sectionTag(GuiGraphics gui, String text, int x, int y) {
        int width = font().width(text);
        gui.fill(x - 4, y - 2, x + width + 5, y + 11, RED);
        gui.drawString(font(), text, x, y, PAPER, false);
    }

    public static void labelOnPaper(GuiGraphics gui, String text, int x, int y) {
        gui.drawString(font(), text, x, y, INK, false);
    }

    public static void muted(GuiGraphics gui, String text, int x, int y) {
        gui.drawString(font(), text, x, y, MUTED, false);
    }

    public static void rule(GuiGraphics gui, int x, int y, int width) {
        gui.fill(x, y, x + width, y + 1, INK);
    }

    public static void field(GuiGraphics gui, int x, int y, int width, int height, boolean focused) {
        gui.fill(x, y, x + width, y + height, WHITE);
        gui.fill(x, y + height - 1, x + width, y + height, INK);
        if (focused) {
            gui.fill(x, y, x + 2, y + height, RED);
        }
    }

    public static void dim(GuiGraphics gui, int width, int height) {
        gui.fill(0, 0, width, height, 0x66000000);
    }

    /**
     * A centered paper note. Screens stay readable at 320x240 by shrinking the
     * card, never by filling the whole viewport with chrome.
     */
    public static void note(GuiGraphics gui, int x, int y, int width, int height,
                            String title, String index) {
        roundedFill(gui, x + 3, y + 4, width, height, 6, 0x33000000);
        roundedFill(gui, x, y, width, height, 6, INK);
        roundedFill(gui, x + 1, y + 1, width - 2, height - 2, 6, PAPER);

        gui.fill(x + 3, y + 7, x + width - 3, y + 34, PAPER_ALT);
        gui.fill(x + 14, y + 13, x + 18, y + 28, RED);
        gui.drawString(font(), truncate(title, width - 54), x + 26, y + 15, INK, false);
        if (index != null && !index.isEmpty()) {
            gui.drawString(font(), index, x + width - 14 - font().width(index), y + 15, MUTED, false);
        }
        gui.fill(x + 1, y + 34, x + width - 1, y + 35, INK);
    }

    /** Pixel-rounded rectangle; a 6 px radius reads as a soft note corner. */
    public static void roundedFill(GuiGraphics gui, int x, int y, int width, int height,
                                   int radius, int color) {
        int r = Math.max(1, Math.min(radius, Math.min(width / 2, height / 2)));
        for (int i = 0; i < r; i++) {
            int inset = r - 1 - i;
            gui.fill(x + inset, y + i, x + width - inset, y + i + 1, color);
        }
        gui.fill(x, y + r, x + width, y + height - r, color);
        for (int i = 0; i < r; i++) {
            int inset = i;
            gui.fill(x + inset, y + height - r + i, x + width - inset, y + height - r + i + 1, color);
        }
    }

    public static int noteWidth(int screenWidth, int preferred) {
        return Math.min(preferred, screenWidth - 24);
    }

    public static int noteHeight(int screenHeight, int preferred) {
        return Math.min(preferred, screenHeight - 24);
    }

    public static int noteX(int screenWidth, int width) {
        return (screenWidth - width) / 2;
    }

    public static int noteY(int screenHeight, int height) {
        return (screenHeight - height) / 2;
    }

    public static String truncate(String value, int maxWidth) {
        Font font = font();
        if (value == null) {
            return "";
        }
        if (font.width(value) <= maxWidth) {
            return value;
        }
        String ellipsis = "...";
        int end = value.length();
        while (end > 0 && font.width(value.substring(0, end) + ellipsis) > maxWidth) {
            end--;
        }
        return value.substring(0, end) + ellipsis;
    }

    public static Component text(String value) {
        return Component.literal(value == null ? "" : value);
    }

    public static Font font() {
        return net.minecraft.client.Minecraft.getInstance().font;
    }

    private SwissUi() {
    }
}
