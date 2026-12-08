package com.areatitle.client;

import com.areatitle.Areatitle;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A GPU texture created from an AWT-rendered discovery card.
 */
public final class TitleTexture implements AutoCloseable {
    private static final AtomicInteger IDS = new AtomicInteger();

    private final ResourceLocation id;
    private final DynamicTexture texture;
    private final int width;
    private final int height;

    private TitleTexture(ResourceLocation id, DynamicTexture texture, int width, int height) {
        this.id = id;
        this.texture = texture;
        this.width = width;
        this.height = height;
    }

    public static TitleTexture create(BufferedImage image) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        NativeImage nativeImage = NativeImage.read(new ByteArrayInputStream(out.toByteArray()));
        DynamicTexture texture = new DynamicTexture(nativeImage);
        ResourceLocation id = new ResourceLocation(Areatitle.MODID, "title/" + IDS.incrementAndGet());
        Minecraft.getInstance().getTextureManager().register(id, texture);
        texture.setFilter(false, false);
        texture.upload();
        return new TitleTexture(id, texture, image.getWidth(), image.getHeight());
    }

    public void blit(GuiGraphics gui, int x, int y, int width, int height, float alpha) {
        // Flush anything the screen already queued before touching the shared
        // Tesselator; otherwise opening a container can leave a half-built buffer.
        gui.flush();
        RenderSystem.setShaderTexture(0, id);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f, 1f, 1f, alpha);

        Matrix4f matrix = gui.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(matrix, x, y + height, 0f).uv(0f, 1f).endVertex();
        buffer.vertex(matrix, x + width, y + height, 0f).uv(1f, 1f).endVertex();
        buffer.vertex(matrix, x + width, y, 0f).uv(1f, 0f).endVertex();
        buffer.vertex(matrix, x, y, 0f).uv(0f, 0f).endVertex();
        BufferUploader.drawWithShader(buffer.end());

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    @Override
    public void close() {
        Minecraft.getInstance().getTextureManager().release(id);
    }
}
