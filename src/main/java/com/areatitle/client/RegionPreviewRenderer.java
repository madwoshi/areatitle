package com.areatitle.client;

import com.areatitle.Areatitle;
import com.areatitle.Config;
import com.areatitle.network.SelectionPacket;
import com.areatitle.registry.ModRegistry;
import com.areatitle.network.ZoneView;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Draws the 3D wand selection and the boundary of the region the player is in.
 */
@Mod.EventBusSubscriber(modid = Areatitle.MODID, value = Dist.CLIENT)
public final class RegionPreviewRenderer {
    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        boolean holdingWand = minecraft.player.getMainHandItem().is(ModRegistry.REGION_WAND.get())
                || minecraft.player.getOffhandItem().is(ModRegistry.REGION_WAND.get());
        // Region outlines are a property of the editing tool, not a permanent
        // overlay: empty hands or any other item show nothing at all.
        if (!holdingWand) {
            return;
        }
        SelectionPacket selection = ZoneClientCache.selectionInCurrentDimension();
        java.util.List<ZoneView> zones = ZoneClientCache.zonesInCurrentDimension();
        ZoneView inside = findInnermost(zones, minecraft.player.position());
        if (selection == null && zones.isEmpty()) {
            return;
        }

        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);

        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();

        // Bright yellow selection: translucent faces plus a thick outline, so the
        // box reads as a glowing marker rather than a thin debug wireframe.
        if (selection != null) {
            AABB box = box(selection.pos1(), selection.pos2());
            if (box != null) {
                VertexConsumer fill = buffers.getBuffer(RenderType.debugFilledBox());
                fillBox(pose, fill, box, 1.0f, 0.84f, 0.12f, 0.16f);
                buffers.endBatch(RenderType.debugFilledBox());

                VertexConsumer lines = buffers.getBuffer(RenderType.lines());
                for (int i = 0; i < 3; i++) {
                    AABB shell = box.inflate(0.002D * i, 0.004D * i, 0.002D * i);
                    LevelRenderer.renderLineBox(pose, lines, shell, 1.0f, 0.88f, 0.15f, 0.95f);
                }
                buffers.endBatch(RenderType.lines());
            }
        }

        if (Config.SHOW_ZONE_BOUNDS.get()) {
            VertexConsumer lines = buffers.getBuffer(RenderType.lines());
            for (ZoneView zone : zones) {
                AABB zoneBox = box(zone.min(), zone.max());
                if (zoneBox == null || zone == inside) {
                    continue;
                }
                LevelRenderer.renderLineBox(pose, lines, zoneBox, 0.35f, 0.85f, 1.0f, 0.38f);
            }
            if (inside != null) {
                LevelRenderer.renderLineBox(pose, lines, box(inside.min(), inside.max()),
                        0.35f, 0.85f, 1.0f, 0.92f);
            }
            buffers.endBatch(RenderType.lines());
        }

        pose.popPose();
    }

    private static void fillBox(PoseStack pose, VertexConsumer consumer, AABB box,
                                float r, float g, float b, float a) {
        Matrix4f m = pose.last().pose();
        float x1 = (float) box.minX;
        float y1 = (float) box.minY;
        float z1 = (float) box.minZ;
        float x2 = (float) box.maxX;
        float y2 = (float) box.maxY;
        float z2 = (float) box.maxZ;
        // bottom / top
        quad(consumer, m, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r, g, b, a);
        quad(consumer, m, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, r, g, b, a);
        // north / south
        quad(consumer, m, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, r, g, b, a);
        quad(consumer, m, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, r, g, b, a);
        // west / east
        quad(consumer, m, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, r, g, b, a);
        quad(consumer, m, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, r, g, b, a);
    }

    private static void quad(VertexConsumer consumer, Matrix4f m,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float r, float g, float b, float a) {
        consumer.vertex(m, ax, ay, az).color(r, g, b, a).endVertex();
        consumer.vertex(m, bx, by, bz).color(r, g, b, a).endVertex();
        consumer.vertex(m, cx, cy, cz).color(r, g, b, a).endVertex();
        consumer.vertex(m, dx, dy, dz).color(r, g, b, a).endVertex();
    }

    private static ZoneView findInnermost(java.util.List<ZoneView> zones, Vec3 position) {
        ZoneView best = null;
        long bestVolume = Long.MAX_VALUE;
        for (ZoneView zone : zones) {
            AABB box = box(zone.min(), zone.max());
            if (box != null && box.contains(position)) {
                long volume = (long) (box.getXsize() * box.getYsize() * box.getZsize());
                if (volume < bestVolume) {
                    bestVolume = volume;
                    best = zone;
                }
            }
        }
        return best;
    }

    private static AABB box(BlockPos a, BlockPos b) {
        if (a == null || b == null) {
            return null;
        }
        return new AABB(
                Math.min(a.getX(), b.getX()),
                Math.min(a.getY(), b.getY()),
                Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1.0D,
                Math.max(a.getY(), b.getY()) + 1.0D,
                Math.max(a.getZ(), b.getZ()) + 1.0D);
    }

    private RegionPreviewRenderer() {
    }
}
