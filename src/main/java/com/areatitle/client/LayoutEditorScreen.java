package com.areatitle.client;

import com.areatitle.Config;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.awt.FileDialog;
import java.awt.Frame;
import java.io.File;
import java.nio.file.Path;

/**
 * Local, per-player title composition editor. Native Minecraft controls only.
 */
public class LayoutEditorScreen extends Screen {
    private static final int[] PRESET_COLORS = {
            0xFFFFFF, 0xFFD166, 0xE23D28, 0x7FE3A0, 0x8FD8FF
    };

    private final Screen parent;
    private final TitleLayout layout = TitleLayout.get();

    private EditBox colorBox;
    private EditBox scaleBox;
    private EditBox offsetXBox;
    private EditBox offsetYBox;
    private EditBox imageXBox;
    private EditBox imageYBox;
    private EditBox imageScaleBox;
    private Button imageEnabledButton;
    private Button imageOnTopButton;

    private boolean imageEnabled;
    private boolean imageOnTop;
    private String notice = "";

    private int left;
    private int top;
    private int right;

    public LayoutEditorScreen(Screen parent) {
        super(Component.translatable("gui.areatitle.layout"));
        this.parent = parent;
        this.imageEnabled = layout.imageEnabled();
        this.imageOnTop = layout.imageOnTop();
    }

    @Override
    protected void init() {
        left = width / 2 - 210;
        right = left + 220;
        top = 48;

        colorBox = field(left, top + 12, 110, 8);
        colorBox.setValue(TitleLayout.formatColor(layout.fontColor()));
        for (int i = 0; i < PRESET_COLORS.length; i++) {
            final int color = PRESET_COLORS[i];
            addRenderableWidget(VanillaUi.button(left + i * 34, top + 38, 30, 18,
                    Component.literal(String.format("#%06X", color).substring(1, 3)),
                    b -> colorBox.setValue(String.format("#%06X", color))));
        }

        scaleBox = numeric(left, top + 82, 80, 4);
        scaleBox.setValue(format(layout.scale()));
        offsetXBox = numeric(left, top + 122, 80, 4);
        offsetXBox.setValue(Integer.toString(layout.offsetX()));
        offsetYBox = numeric(left + 90, top + 122, 80, 4);
        offsetYBox.setValue(Integer.toString(layout.offsetY()));

        imageXBox = numeric(right, top + 78, 80, 4);
        imageXBox.setValue(Integer.toString(layout.imageX()));
        imageYBox = numeric(right + 90, top + 78, 80, 4);
        imageYBox.setValue(Integer.toString(layout.imageY()));
        imageScaleBox = numeric(right, top + 116, 80, 4);
        imageScaleBox.setValue(format(layout.imageScale()));

        addRenderableWidget(VanillaUi.button(right, top + 12, 96, 20,
                Component.translatable("gui.areatitle.choose_png"), b -> choosePng()));
        addRenderableWidget(VanillaUi.button(right + 102, top + 12, 96, 20,
                Component.translatable("gui.areatitle.clear_png"), b -> clearPng()));

        imageEnabledButton = addRenderableWidget(VanillaUi.button(right, top + 144, 96, 20,
                imageEnabledLabel(), b -> {
                    if (!layout.hasImage()) {
                        notice = Component.translatable("gui.areatitle.no_png").getString();
                        return;
                    }
                    imageEnabled = !imageEnabled;
                    b.setMessage(imageEnabledLabel());
                }));
        imageOnTopButton = addRenderableWidget(VanillaUi.button(right + 102, top + 144, 96, 20,
                imageOnTopLabel(), b -> {
                    imageOnTop = !imageOnTop;
                    b.setMessage(imageOnTopLabel());
                }));

        int footer = top + 176;
        addRenderableWidget(VanillaUi.button(left, footer, 90, 20,
                Component.translatable("gui.areatitle.save"), b -> save()));
        addRenderableWidget(VanillaUi.button(left + 96, footer, 90, 20,
                Component.translatable("gui.areatitle.reset"), b -> reset()));
        addRenderableWidget(VanillaUi.button(left + 192, footer, 90, 20,
                Component.translatable("gui.cancel"), b -> onClose()));
        setInitialFocus(colorBox);
    }

    private EditBox field(int x, int y, int w, int max) {
        EditBox box = VanillaUi.field(font, x, y, w, "", max);
        addRenderableWidget(box);
        return box;
    }

    private EditBox numeric(int x, int y, int w, int max) {
        EditBox box = field(x, y, w, max);
        box.setFilter(value -> value.isEmpty() || value.matches("-?\\d{1,4}"));
        return box;
    }

    private Component imageEnabledLabel() {
        return Component.translatable(imageEnabled ? "gui.areatitle.png_on" : "gui.areatitle.png_off");
    }

    private Component imageOnTopLabel() {
        return Component.translatable(imageOnTop ? "gui.areatitle.png_on_top" : "gui.areatitle.png_behind");
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        super.render(gui, mouseX, mouseY, partialTick);
        VanillaUi.centered(gui, font, title, width / 2, 20);

        VanillaUi.label(gui, font, Component.translatable("gui.areatitle.font_color"), left, top);
        VanillaUi.muted(gui, font, Component.literal("HEX"), left + 114, top + 18);
        VanillaUi.label(gui, font, Component.literal("SCALE"), left, top + 70);
        VanillaUi.label(gui, font, Component.literal("OFFSET X"), left, top + 110);
        VanillaUi.label(gui, font, Component.literal("OFFSET Y"), left + 90, top + 110);

        String png = layout.hasImage()
                ? "custom.png  " + layout.image().getWidth() + "x" + layout.image().getHeight()
                : Component.translatable("gui.areatitle.no_png").getString();
        VanillaUi.muted(gui, font, Component.literal(VanillaUi.cut(png, 40)), right, top + 36);
        VanillaUi.muted(gui, font, Component.literal("MAX " + Config.MAX_CUSTOM_IMAGE_SIZE.get() + " x "
                + Config.MAX_CUSTOM_IMAGE_SIZE.get()), right, top + 46);
        VanillaUi.label(gui, font, Component.literal("PNG X / Y"), right, top + 64);
        VanillaUi.label(gui, font, Component.literal("PNG SCALE"), right, top + 104);

        if (!notice.isEmpty()) {
            VanillaUi.muted(gui, font, Component.literal(VanillaUi.cut(notice, 80)), left, top + 158);
        }
    }

    private void choosePng() {
        try {
            FileDialog dialog = new FileDialog((Frame) null,
                    Component.translatable("gui.areatitle.choose_png").getString(), FileDialog.LOAD);
            dialog.setFilenameFilter((dir, name) -> name != null
                    && name.toLowerCase(java.util.Locale.ROOT).endsWith(".png"));
            dialog.setVisible(true);
            String name = dialog.getFile();
            String directory = dialog.getDirectory();
            dialog.dispose();
            if (name == null || directory == null) {
                return;
            }
            File source = new File(directory, name);
            layout.uploadImage(Path.of(source.getAbsolutePath()));
            imageEnabled = true;
            notice = "";
        } catch (Throwable throwable) {
            notice = throwable.getMessage() == null ? "PNG ERROR" : throwable.getMessage();
        }
    }

    private void clearPng() {
        layout.clearImage();
        imageEnabled = false;
        notice = Component.translatable("gui.areatitle.png_cleared").getString();
    }

    private void reset() {
        layout.reset();
        imageEnabled = false;
        imageOnTop = true;
        refreshFields();
        notice = Component.translatable("gui.areatitle.reset_done").getString();
    }

    private void refreshFields() {
        colorBox.setValue(TitleLayout.formatColor(layout.fontColor()));
        scaleBox.setValue(format(layout.scale()));
        offsetXBox.setValue(Integer.toString(layout.offsetX()));
        offsetYBox.setValue(Integer.toString(layout.offsetY()));
        imageXBox.setValue(Integer.toString(layout.imageX()));
        imageYBox.setValue(Integer.toString(layout.imageY()));
        imageScaleBox.setValue(format(layout.imageScale()));
        imageEnabledButton.setMessage(imageEnabledLabel());
        imageOnTopButton.setMessage(imageOnTopLabel());
    }

    private void save() {
        int color = TitleLayout.parseColor(colorBox.getValue());
        double scale = parseDouble(scaleBox, layout.scale(), 0.5D, 2.0D);
        int offsetX = parseInt(offsetXBox, layout.offsetX(), -500, 500);
        int offsetY = parseInt(offsetYBox, layout.offsetY(), -500, 500);
        int imageX = parseInt(imageXBox, layout.imageX(), 0, 2048);
        int imageY = parseInt(imageYBox, layout.imageY(), 0, 620);
        double imageScale = parseDouble(imageScaleBox, layout.imageScale(), 0.25D, 2.0D);

        layout.setFontColor(color);
        layout.setScale(scale);
        layout.setOffsetX(offsetX);
        layout.setOffsetY(offsetY);
        layout.setImageX(imageX);
        layout.setImageY(imageY);
        layout.setImageScale(imageScale);
        layout.setImageOnTop(imageOnTop);
        layout.setImageEnabled(imageEnabled && layout.image() != null);
        layout.save();
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    private int parseInt(EditBox box, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(box.getValue().trim())));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private double parseDouble(EditBox box, double fallback, double min, double max) {
        try {
            return Math.max(min, Math.min(max, Double.parseDouble(box.getValue().trim())));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String format(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            save();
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
