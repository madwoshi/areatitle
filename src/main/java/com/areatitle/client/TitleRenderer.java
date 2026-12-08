package com.areatitle.client;

import com.areatitle.Areatitle;
import com.areatitle.Config;
import com.areatitle.network.TitlePacket;
import net.minecraft.network.chat.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Renders a discovery card with AWT. Using AWT instead of the vanilla font
 * pipeline is what makes the thin CJK display face and the Endfield glyphs
 * practical at large sizes.
 */
public final class TitleRenderer {
    private static final int CANVAS_WIDTH = 2048;
    private static final int CANVAS_HEIGHT = 620;
    private static final float MAX_TEXT_WIDTH = 1900f;

    private static final Font CJK = loadFont("/assets/areatitle/font/title_cjk.otf", Font.SANS_SERIF);
    private static final Font DISPLAY = loadFont("/assets/areatitle/font/title_display.ttf", Font.MONOSPACED);

    public record RenderedTitle(BufferedImage image) {
    }

    public static CompletableFuture<RenderedTitle> renderAsync(TitlePacket packet) {
        return CompletableFuture.supplyAsync(() -> render(packet));
    }

    public static RenderedTitle render(TitlePacket packet) {
        String title = clean(packet.title().getString());
        if (title.isEmpty()) {
            title = "?";
        }
        String kicker = clean(Component.translatable(packet.kickerKey()).getString()).toUpperCase(Locale.ROOT);
        String subtitle = clean(Component.translatable(packet.subtitleKey()).getString());
        String code = clean(packet.code());
        Color accent = new Color(packet.accent() & 0xFFFFFF);
        TitleLayout layout = TitleLayout.get();
        Color fontColor = layout.awtFontColor();

        BufferedImage image = new BufferedImage(CANVAS_WIDTH, CANVAS_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        float centerX = CANVAS_WIDTH / 2f;

        if (!layout.imageOnTop()) {
            drawCustomImage(g, layout);
        }

        if (packet.plain()) {
            renderPlain(g, title, centerX, fontColor);
            if (layout.imageOnTop()) {
                drawCustomImage(g, layout);
            }
            g.dispose();
            return new RenderedTitle(image);
        }

        // Small kicker, e.g. NEW BIOME / 新群系.
        Font kickerFont = CJK.deriveFont(34f);
        float kickerWidth = drawSpaced(g, kicker, kickerFont, centerX, 92f, 10f,
                withAlpha(fontColor, 205), 0);
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 220));
        g.fillRect((int) (centerX - kickerWidth / 2f - 46f), 78, 26, 3);

        // Main title. Latin-only titles may optionally use the Endfield display face.
        boolean endfieldStyle = Config.ENDFIELD_MAIN_FONT.get() && isDisplayableAsEndfield(title);
        String mainText = endfieldStyle ? title.toUpperCase(Locale.ROOT) : title;
        Font baseFont = endfieldStyle ? DISPLAY : CJK;
        boolean cjk = hasCjk(mainText);
        float size = 250f;
        Font titleFont;
        float spacing;
        while (true) {
            titleFont = baseFont.deriveFont(size);
            spacing = cjk ? size * 0.070f : size * 0.040f;
            if (measureSpaced(g, mainText, titleFont, spacing) <= MAX_TEXT_WIDTH || size <= 30f) {
                break;
            }
            size -= 3f;
        }
        FontMetrics titleMetrics = g.getFontMetrics(titleFont);
        float titleWidth = measureSpaced(g, mainText, titleFont, spacing);
        float blockHeight = titleMetrics.getHeight();
        float blockTop = 128f;
        float blockSpace = 282f;
        float baseline = blockTop + Math.max(0f, (blockSpace - blockHeight) / 2f) + titleMetrics.getAscent();

        if (Config.SHOW_SHADOW.get()) {
            drawShadow(g, centerX, blockTop + blockSpace / 2f,
                    Math.min(titleWidth * 0.62f, 900f), Math.min(size * 0.62f, 118f));
        }
        drawSpaced(g, mainText, titleFont, centerX, baseline, spacing, fontColor, 0);

        // Divider with end caps.
        drawDivider(g, 180, CANVAS_WIDTH - 180, 432, accent);

        // Secondary English line with a soft bottom fade.
        BufferedImage subtitleLayer = new BufferedImage(CANVAS_WIDTH, 120, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = subtitleLayer.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        sg.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        drawSpaced(sg, subtitle, CJK.deriveFont(48f), centerX, 70f, 11f,
                withAlpha(fontColor, 230), 0);
        sg.dispose();
        fadeVertical(subtitleLayer, 38, 112, 235, 70);
        g.drawImage(subtitleLayer, 0, 430, null);

        // Decorative Endfield code line.
        if (Config.SHOW_CODE_LINE.get() && !code.isEmpty()) {
            BufferedImage codeLayer = new BufferedImage(CANVAS_WIDTH, 80, BufferedImage.TYPE_INT_ARGB);
            Graphics2D cg = codeLayer.createGraphics();
            cg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            cg.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            drawSpaced(cg, code, DISPLAY.deriveFont(38f), centerX, 50f, 12f,
                    withAlpha(fontColor, 200), 0);
            cg.dispose();
            fadeVertical(codeLayer, 30, 68, 215, 50);
            g.drawImage(codeLayer, 0, 532, null);
        }

        if (layout.imageOnTop()) {
            drawCustomImage(g, layout);
        }
        g.dispose();
        return new RenderedTitle(image);
    }

    /**
     * Biome cards are deliberately plain: one large title, no kicker,
     * subtitle, divider, code line, accent or shadow.
     */
    private static void renderPlain(Graphics2D g, String title, float centerX, Color fontColor) {
        boolean endfieldStyle = Config.ENDFIELD_MAIN_FONT.get() && isDisplayableAsEndfield(title);
        String mainText = endfieldStyle ? title.toUpperCase(Locale.ROOT) : title;
        Font baseFont = endfieldStyle ? DISPLAY : CJK;
        boolean cjk = hasCjk(mainText);
        float size = 260f;
        Font titleFont;
        float spacing;
        while (true) {
            titleFont = baseFont.deriveFont(size);
            spacing = cjk ? size * 0.070f : size * 0.040f;
            if (measureSpaced(g, mainText, titleFont, spacing) <= MAX_TEXT_WIDTH || size <= 30f) {
                break;
            }
            size -= 3f;
        }
        FontMetrics metrics = g.getFontMetrics(titleFont);
        float width = measureSpaced(g, mainText, titleFont, spacing);
        float baseline = CANVAS_HEIGHT / 2f - metrics.getHeight() / 2f + metrics.getAscent();
        if (Config.SHOW_SHADOW.get()) {
            drawShadow(g, centerX, CANVAS_HEIGHT / 2f,
                    Math.min(width * 0.58f, 900f), Math.min(size * 0.58f, 110f), 0.13f);
        }
        drawSpaced(g, mainText, titleFont, centerX, baseline, spacing, fontColor, 0);
    }

    public static byte[] toPng(RenderedTitle rendered) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(rendered.image(), "png", out);
            return out.toByteArray();
        } catch (Exception exception) {
            Areatitle.LOGGER.error("Failed to encode discovery title", exception);
            return null;
        }
    }

    private static String clean(String value) {
        if (value == null) {
            return "";
        }
        String cleaned = value.replace('\n', ' ').replace('\r', ' ').trim();
        return cleaned.length() > 48 ? cleaned.substring(0, 48) : cleaned;
    }

    private static boolean hasCjk(String value) {
        return value.codePoints().anyMatch(codePoint -> {
            Character.UnicodeScript script = Character.UnicodeScript.of(codePoint);
            return script == Character.UnicodeScript.HAN
                    || script == Character.UnicodeScript.HIRAGANA
                    || script == Character.UnicodeScript.KATAKANA
                    || script == Character.UnicodeScript.HANGUL;
        });
    }

    private static boolean isDisplayableAsEndfield(String value) {
        boolean hasLetter = false;
        for (int i = 0; i < value.length(); ) {
            int codePoint = value.codePointAt(i);
            i += Character.charCount(codePoint);
            if (Character.isWhitespace(codePoint)) {
                continue;
            }
            if (!DISPLAY.canDisplay(codePoint) && !DISPLAY.canDisplay(Character.toUpperCase(codePoint))) {
                return false;
            }
            hasLetter |= Character.isLetter(codePoint);
        }
        return hasLetter;
    }

    private static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    private static void drawCustomImage(Graphics2D g, TitleLayout layout) {
        if (!layout.imageEnabled()) {
            return;
        }
        BufferedImage image = layout.image();
        if (image == null) {
            return;
        }
        int width = Math.max(1, (int) Math.round(image.getWidth() * layout.imageScale()));
        int height = Math.max(1, (int) Math.round(image.getHeight() * layout.imageScale()));
        g.drawImage(image, layout.imageX(), layout.imageY(), width, height, null);
    }

    private static float measureSpaced(Graphics2D g, String text, Font font, float spacing) {
        FontMetrics metrics = g.getFontMetrics(font);
        float width = 0f;
        int count = 0;
        for (int i = 0; i < text.length(); ) {
            int codePoint = text.codePointAt(i);
            i += Character.charCount(codePoint);
            String glyph = new String(Character.toChars(codePoint));
            width += metrics.stringWidth(glyph);
            count++;
        }
        return width + Math.max(0, count - 1) * spacing;
    }

    private static float drawSpaced(Graphics2D g, String text, Font font, float centerX, float baseline,
                                    float spacing, Color color, int outlineRadius) {
        float width = measureSpaced(g, text, font, spacing);
        FontMetrics metrics = g.getFontMetrics(font);
        float x = centerX - width / 2f;

        if (outlineRadius > 0) {
            g.setFont(font);
            g.setColor(new Color(0, 0, 0, 105));
            for (int dx = -outlineRadius; dx <= outlineRadius; dx += outlineRadius) {
                for (int dy = -outlineRadius; dy <= outlineRadius; dy += outlineRadius) {
                    if (dx == 0 && dy == 0) {
                        continue;
                    }
                    float xx = x;
                    for (int i = 0; i < text.length(); ) {
                        int codePoint = text.codePointAt(i);
                        i += Character.charCount(codePoint);
                        String glyph = new String(Character.toChars(codePoint));
                        g.drawString(glyph, xx + dx, baseline + dy);
                        xx += metrics.stringWidth(glyph) + spacing;
                    }
                }
            }
        }

        g.setFont(font);
        g.setColor(color);
        float xx = x;
        for (int i = 0; i < text.length(); ) {
            int codePoint = text.codePointAt(i);
            i += Character.charCount(codePoint);
            String glyph = new String(Character.toChars(codePoint));
            g.drawString(glyph, xx, baseline);
            xx += metrics.stringWidth(glyph) + spacing;
        }
        return width;
    }

    private static void drawDivider(Graphics2D g, int x1, int x2, int y, Color accent) {
        int width = x2 - x1;
        for (int i = 0; i < width; i++) {
            float t = i / (float) width;
            float alpha = (float) Math.sin(Math.PI * t);
            alpha *= alpha;
            g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), (int) (165 * alpha)));
            g.fillRect(x1 + i, y, 1, 2);
        }
        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 230));
        g.fillRect(x1, y - 5, 3, 12);
        g.fillRect(x2 - 3, y - 5, 3, 12);
    }

    private static void drawShadow(Graphics2D g, float centerX, float centerY, float radiusX, float radiusY) {
        drawShadow(g, centerX, centerY, radiusX, radiusY, 0.26f);
    }

    private static void drawShadow(Graphics2D g, float centerX, float centerY, float radiusX, float radiusY, float strength) {
        for (int i = 12; i >= 1; i--) {
            float k = i / 12f;
            float alpha = strength * (1 - k) * (1 - k);
            g.setColor(new Color(0, 0, 0, (int) (255 * alpha)));
            g.fill(new Ellipse2D.Float(centerX - radiusX * k, centerY - radiusY * k,
                    radiusX * 2 * k, radiusY * 2 * k));
        }
    }

    private static void fadeVertical(BufferedImage image, int fromY, int toY, int topAlpha, int bottomAlpha) {
        int width = image.getWidth();
        for (int y = fromY; y <= toY && y < image.getHeight(); y++) {
            float t = (y - fromY) / (float) Math.max(1, toY - fromY);
            float factor = (topAlpha + (bottomAlpha - topAlpha) * t) / 255f;
            for (int x = 0; x < width; x++) {
                int argb = image.getRGB(x, y);
                int alpha = argb >>> 24;
                if (alpha == 0) {
                    continue;
                }
                int newAlpha = Math.max(0, Math.min(255, (int) (alpha * factor)));
                image.setRGB(x, y, (newAlpha << 24) | (argb & 0xFFFFFF));
            }
        }
    }

    private static Font loadFont(String resource, String fallbackFamily) {
        try (InputStream stream = TitleRenderer.class.getResourceAsStream(resource)) {
            if (stream == null) {
                Areatitle.LOGGER.error("Missing bundled font {}", resource);
                return new Font(fallbackFamily, Font.BOLD, 100).deriveFont(100f);
            }
            return Font.createFont(Font.TRUETYPE_FONT, stream).deriveFont(100f);
        } catch (Exception exception) {
            Areatitle.LOGGER.error("Failed to load bundled font {}", resource, exception);
            return new Font(fallbackFamily, Font.BOLD, 100).deriveFont(100f);
        }
    }

    private TitleRenderer() {
    }
}
