package com.areatitle.client;

import com.areatitle.Areatitle;
import com.areatitle.Config;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraftforge.fml.loading.FMLPaths;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/**
 * Per-player title composition, stored beside the game config:
 * config/areatitle/layout.json and config/areatitle/custom.png.
 *
 * All geometry is in UI pixels / canvas pixels, never in world units, so the
 * layout follows the player's GUI scale and stays independent of resolution.
 */
public final class TitleLayout {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String DEFAULT_COLOR = "#FFFFFF";

    private static volatile TitleLayout instance;

    private int fontColor = 0xFFFFFFFF;
    private double scale = 1.0D;
    private int offsetX;
    private int offsetY;
    private boolean imageEnabled;
    private boolean imageOnTop = true;
    private int imageX = 1800;
    private int imageY = 30;
    private double imageScale = 1.0D;

    private BufferedImage image;
    private boolean imageDirty = true;

    public static synchronized TitleLayout get() {
        if (instance == null) {
            instance = new TitleLayout();
            instance.load();
        }
        return instance;
    }

    public static Path directory() {
        return FMLPaths.CONFIGDIR.get().resolve(Areatitle.MODID);
    }

    public static Path layoutFile() {
        return directory().resolve("layout.json");
    }

    public static Path imageFile() {
        return directory().resolve("custom.png");
    }

    public static synchronized void reloadFromDisk() {
        instance = new TitleLayout();
        instance.load();
    }

    public void load() {
        Path file = layoutFile();
        if (!Files.isRegularFile(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            fontColor = parseColor(json.has("fontColor") ? json.get("fontColor").getAsString() : DEFAULT_COLOR);
            scale = clamp(json.has("scale") ? json.get("scale").getAsDouble() : 1.0D, 0.5D, 2.0D);
            offsetX = (int) clamp(json.has("offsetX") ? json.get("offsetX").getAsInt() : 0, -500, 500);
            offsetY = (int) clamp(json.has("offsetY") ? json.get("offsetY").getAsInt() : 0, -500, 500);
            imageEnabled = json.has("imageEnabled") && json.get("imageEnabled").getAsBoolean();
            imageOnTop = !json.has("imageOnTop") || json.get("imageOnTop").getAsBoolean();
            imageX = (int) clamp(json.has("imageX") ? json.get("imageX").getAsInt() : 1800, 0, 2048);
            imageY = (int) clamp(json.has("imageY") ? json.get("imageY").getAsInt() : 30, 0, 620);
            imageScale = clamp(json.has("imageScale") ? json.get("imageScale").getAsDouble() : 1.0D, 0.25D, 2.0D);
            imageDirty = true;
        } catch (Exception exception) {
            Areatitle.LOGGER.warn("Could not read {}", file, exception);
        }
    }

    public void save() {
        Path file = layoutFile();
        try {
            Files.createDirectories(directory());
            JsonObject json = new JsonObject();
            json.addProperty("version", 1);
            json.addProperty("fontColor", formatColor(fontColor));
            json.addProperty("scale", round(scale));
            json.addProperty("offsetX", offsetX);
            json.addProperty("offsetY", offsetY);
            json.addProperty("imageEnabled", imageEnabled);
            json.addProperty("imageOnTop", imageOnTop);
            json.addProperty("imageX", imageX);
            json.addProperty("imageY", imageY);
            json.addProperty("imageScale", round(imageScale));
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
        } catch (IOException exception) {
            Areatitle.LOGGER.error("Could not save {}", file, exception);
        }
    }

    /** Reset every layout value and remove the uploaded PNG. */
    public void reset() {
        fontColor = 0xFFFFFFFF;
        scale = 1.0D;
        offsetX = 0;
        offsetY = 0;
        imageEnabled = false;
        imageOnTop = true;
        imageX = 1800;
        imageY = 30;
        imageScale = 1.0D;
        image = null;
        imageDirty = false;
        try {
            Files.deleteIfExists(imageFile());
        } catch (IOException exception) {
            Areatitle.LOGGER.warn("Could not delete {}", imageFile(), exception);
        }
        save();
    }

    /**
     * Copy a PNG into config/areatitle/custom.png.
     *
     * @throws IOException when the file is not an image, or is larger than the
     *                     configured maxCustomImageSize on either axis.
     */
    public void uploadImage(Path source) throws IOException {
        BufferedImage candidate = ImageIO.read(source.toFile());
        if (candidate == null) {
            throw new IOException("not a readable PNG");
        }
        int max = Math.max(16, Config.MAX_CUSTOM_IMAGE_SIZE.get());
        if (candidate.getWidth() > max || candidate.getHeight() > max) {
            throw new IOException("image is " + candidate.getWidth() + "x" + candidate.getHeight()
                    + ", limit is " + max + "x" + max);
        }
        Files.createDirectories(directory());
        Files.copy(source, imageFile(), StandardCopyOption.REPLACE_EXISTING);
        image = candidate;
        imageDirty = false;
        imageEnabled = true;
        save();
    }

    public void clearImage() {
        imageEnabled = false;
        image = null;
        imageDirty = false;
        try {
            Files.deleteIfExists(imageFile());
        } catch (IOException exception) {
            Areatitle.LOGGER.warn("Could not delete {}", imageFile(), exception);
        }
        save();
    }

    public BufferedImage image() {
        if (!imageEnabled) {
            return null;
        }
        if (imageDirty) {
            imageDirty = false;
            image = null;
            Path file = imageFile();
            if (Files.isRegularFile(file)) {
                try {
                    image = ImageIO.read(file.toFile());
                } catch (IOException exception) {
                    Areatitle.LOGGER.warn("Could not read {}", file, exception);
                }
            }
        }
        return image;
    }

    public boolean hasImage() {
        return image() != null;
    }

    public static Color parseColorValue(String value) {
        return new Color(parseColor(value), true);
    }

    public static int parseColor(String value) {
        String text = value == null ? "" : value.trim();
        if (text.startsWith("#")) {
            text = text.substring(1);
        }
        try {
            if (text.length() == 6) {
                return 0xFF000000 | Integer.parseInt(text, 16);
            }
            if (text.length() == 8) {
                return (int) Long.parseLong(text, 16);
            }
        } catch (NumberFormatException ignored) {
            // fall through to default
        }
        return 0xFFFFFFFF;
    }

    public static String formatColor(int argb) {
        return String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double round(double value) {
        return Math.round(value * 100.0D) / 100.0D;
    }

    public int fontColor() {
        return fontColor;
    }

    public Color awtFontColor() {
        return new Color(fontColor, true);
    }

    public void setFontColor(int fontColor) {
        this.fontColor = 0xFF000000 | (fontColor & 0xFFFFFF);
    }

    public double scale() {
        return scale;
    }

    public void setScale(double scale) {
        this.scale = clamp(scale, 0.5D, 2.0D);
    }

    public int offsetX() {
        return offsetX;
    }

    public void setOffsetX(int offsetX) {
        this.offsetX = (int) clamp(offsetX, -500, 500);
    }

    public int offsetY() {
        return offsetY;
    }

    public void setOffsetY(int offsetY) {
        this.offsetY = (int) clamp(offsetY, -500, 500);
    }

    public boolean imageEnabled() {
        return imageEnabled;
    }

    public void setImageEnabled(boolean imageEnabled) {
        this.imageEnabled = imageEnabled;
        imageDirty = true;
    }

    public boolean imageOnTop() {
        return imageOnTop;
    }

    public void setImageOnTop(boolean imageOnTop) {
        this.imageOnTop = imageOnTop;
    }

    public int imageX() {
        return imageX;
    }

    public void setImageX(int imageX) {
        this.imageX = (int) clamp(imageX, 0, 2048);
    }

    public int imageY() {
        return imageY;
    }

    public void setImageY(int imageY) {
        this.imageY = (int) clamp(imageY, 0, 620);
    }

    public double imageScale() {
        return imageScale;
    }

    public void setImageScale(double imageScale) {
        this.imageScale = clamp(imageScale, 0.25D, 2.0D);
    }

    private TitleLayout() {
    }
}
