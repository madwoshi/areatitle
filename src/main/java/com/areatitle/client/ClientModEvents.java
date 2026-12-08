package com.areatitle.client;

import com.areatitle.Areatitle;
import com.areatitle.registry.ModRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Areatitle.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientModEvents {
    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("discovery_title", (forgeGui, graphics, partialTick, width, height) -> TitleClientHandler.render(graphics, partialTick));
    }

    private ClientModEvents() {
    }
}
