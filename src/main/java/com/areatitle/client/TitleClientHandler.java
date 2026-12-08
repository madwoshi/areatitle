package com.areatitle.client;

import com.areatitle.Areatitle;
import com.areatitle.Config;
import com.areatitle.network.TitlePacket;
import com.areatitle.zone.ZoneSound;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Owns the currently displayed discovery card and its audio cue.
 */
public final class TitleClientHandler {
    private static TitleTexture current;
    private static CompletableFuture<TitleRenderer.RenderedTitle> pending;
    private static long pendingId;
    private static long requestId;
    private static int age;
    private static int total;
    private static int fadeOut;
    private static long ticks;
    private static final List<QueuedCue> queued = new ArrayList<>();

    public static void show(TitlePacket packet) {
        long id = ++requestId;
        pendingId = id;
        pending = CompletableFuture.supplyAsync(() -> TitleRenderer.render(packet), Util.backgroundExecutor());
        scheduleSounds(packet);
    }

    public static void tick() {
        ticks++;
        playDueSounds();
        if (pending != null && pending.isDone()) {
            long id = pendingId;
            try {
                TitleRenderer.RenderedTitle rendered = pending.join();
                if (id != requestId || rendered == null) {
                    return;
                }
                TitleTexture texture = TitleTexture.create(rendered.image());
                closeCurrent();
                current = texture;
                age = 0;
                fadeOut = Math.max(1, Config.FADE_OUT_TICKS.get());
                total = Math.max(20, Config.TITLE_DURATION_TICKS.get()) + fadeOut;
            } catch (Exception exception) {
                Areatitle.LOGGER.error("Failed to upload discovery title texture", exception);
            } finally {
                pending = null;
            }
        }

        if (current != null) {
            age++;
            if (age >= total) {
                closeCurrent();
            }
        }
    }

    public static void render(GuiGraphics gui, float partialTick) {
        if (current == null) {
            return;
        }
        // Never draw the discovery card over an open inventory / container / menu.
        // Besides being visually wrong, drawing raw buffers while a Screen owns the
        // GUI batch has caused crashes on some renderers.
        if (Minecraft.getInstance().screen != null) {
            return;
        }
        float alpha = 1f;
        float fadeStart = total - fadeOut;
        if (age >= fadeStart) {
            alpha = (total - age - partialTick) / (float) fadeOut;
        }
        alpha = Mth.clamp(alpha, 0f, 1f);
        if (alpha <= 0.01f) {
            return;
        }

        int screenWidth = gui.guiWidth();
        int screenHeight = gui.guiHeight();
        TitleLayout layout = TitleLayout.get();
        float scale = Config.TITLE_SCALE.get().floatValue() * (float) layout.scale();
        int width = (int) (screenWidth * 0.82f * scale);
        width = Math.min(width, (int) (screenWidth * 0.98f));
        int height = (int) (width * (current.height() / (float) current.width()));
        int x = (screenWidth - width) / 2 + layout.offsetX();
        int y = (int) (screenHeight * 0.17f + Config.TITLE_Y_OFFSET.get()) + layout.offsetY();
        x = Math.max(-width / 2, Math.min(screenWidth - width / 2, x));
        if (y + height > screenHeight - 6) {
            y = Math.max(2, screenHeight - height - 6);
        }
        try {
            current.blit(gui, x, y, width, height, alpha);
        } catch (RuntimeException exception) {
            Areatitle.LOGGER.error("Failed to draw discovery title", exception);
            closeCurrent();
        }
    }

    public static void clear() {
        requestId++;
        pendingId = 0;
        if (pending != null) {
            pending.cancel(false);
            pending = null;
        }
        closeCurrent();
        queued.clear();
    }

    private static void closeCurrent() {
        if (current != null) {
            current.close();
            current = null;
        }
        age = 0;
        total = 0;
    }

    private static void scheduleSounds(TitlePacket packet) {
        queued.clear();
        if (!packet.playSound() || Config.MUTE_SOUND.get()) {
            return;
        }
        long base = ticks;
        for (ZoneSound cue : packet.sounds()) {
            // Delay is measured from entering the region, not from the card's fade-out.
            queued.add(new QueuedCue(base + cue.delaySeconds() * 20L, cue.soundId(),
                    packet.volume(), packet.pitch()));
        }
    }

    private static void playDueSounds() {
        if (queued.isEmpty() || Config.MUTE_SOUND.get()) {
            return;
        }
        Iterator<QueuedCue> iterator = queued.iterator();
        while (iterator.hasNext()) {
            QueuedCue cue = iterator.next();
            if (cue.dueTick() <= ticks) {
                iterator.remove();
                // A missing/removed sound falls back to the bundled cue instead of going silent.
                SoundEvent event = SoundCatalog.resolveOrFallback(cue.soundId());
                if (event != null) {
                    play(event, cue.volume(), cue.pitch());
                }
            }
        }
    }

    private static void play(SoundEvent event, float volume, float pitch) {
        SimpleSoundInstance instance = new SimpleSoundInstance(
                event.getLocation(), SoundSource.MASTER, volume, pitch,
                SoundInstance.createUnseededRandom(), false, 0,
                SoundInstance.Attenuation.NONE, 0.0D, 0.0D, 0.0D, true);
        Minecraft.getInstance().getSoundManager().play(instance);
    }

    private record QueuedCue(long dueTick, String soundId, float volume, float pitch) {
    }

    private TitleClientHandler() {
    }
}
