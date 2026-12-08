package com.areatitle;

import com.areatitle.command.ZoneCommand;
import com.areatitle.network.ModNetwork;
import com.areatitle.registry.ModRegistry;
import com.areatitle.server.ZoneEvents;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

/**
 * Area Title - discovery title cards for biomes, dimensions and mapped 3D regions.
 */
@Mod(Areatitle.MODID)
public class Areatitle {
    public static final String MODID = "areatitle";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Areatitle() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModRegistry.register(modBus);
        ModNetwork.register();

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);

        MinecraftForge.EVENT_BUS.register(ZoneEvents.class);
        MinecraftForge.EVENT_BUS.register(ZoneCommand.class);
    }
}
