package com.areatitle.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** Flat rectangular button with an ink rule and one red hover detail. */
public final class SwissButton extends AbstractWidget {
    public enum Style {
        PRIMARY, GHOST, DANGER, QUIET
    }

    private final Runnable action;
    private final Style style;
    private boolean alignLeft;
    private boolean selected;

    public SwissButton(int x, int y, int width, int height, Component message, Style style, Runnable action) {
        super(x, y, width, height, message);
        this.style = style;
        this.action = action;
    }

    public SwissButton alignLeft() {
        this.alignLeft = true;
        return this;
    }

    public SwissButton selected(boolean selected) {
        this.selected = selected;
        return this;
    }

    public void setLabel(String label) {
        setMessage(SwissUi.text(label));
    }

    @Override
    protected void renderWidget(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        boolean hover = isHoveredOrFocused();
        int background;
        int foreground;
        switch (style) {
            case PRIMARY -> {
                background = SwissUi.INK;
                foreground = SwissUi.WHITE;
            }
            case DANGER -> {
                background = SwissUi.RED;
                foreground = SwissUi.WHITE;
            }
            case QUIET -> {
                background = SwissUi.PAPER;
                foreground = SwissUi.MUTED;
            }
            default -> {
                background = SwissUi.PAPER;
                foreground = SwissUi.INK;
            }
        }
        if (selected) {
            background = SwissUi.INK;
            foreground = SwissUi.WHITE;
        }
        if (!active) {
            background = SwissUi.PAPER_ALT;
            foreground = SwissUi.MUTED;
        }
        gui.fill(getX(), getY(), getX() + width, getY() + height, background);
        if (style == Style.GHOST || style == Style.QUIET) {
            gui.fill(getX(), getY(), getX() + width, getY() + 1, SwissUi.INK);
            gui.fill(getX(), getY() + height - 1, getX() + width, getY() + height, SwissUi.INK);
        }
        if (hover && active) {
            gui.fill(getX(), getY() + height - 2, getX() + width, getY() + height, SwissUi.RED);
        }
        String label = getMessage().getString();
        int textY = getY() + (height - 8) / 2;
        if (alignLeft || selected) {
            gui.drawString(SwissUi.font(), SwissUi.truncate(label, width - 12), getX() + 6, textY, foreground, false);
        } else {
            gui.drawString(SwissUi.font(), SwissUi.truncate(label, width - 8),
                    getX() + (width - SwissUi.font().width(label)) / 2, textY, foreground, false);
        }
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        if (active && action != null) {
            action.run();
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
