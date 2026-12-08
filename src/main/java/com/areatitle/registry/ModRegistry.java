package com.areatitle.registry;

import com.areatitle.Areatitle;
import com.areatitle.item.RegionWandItem;
import com.areatitle.menu.ZoneNameMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRegistry {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Areatitle.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, Areatitle.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Areatitle.MODID);

    public static final RegistryObject<Item> REGION_WAND = ITEMS.register("region_wand",
            () -> new RegionWandItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));

    public static final RegistryObject<MenuType<?>> ZONE_NAME_MENU = MENUS.register("zone_name",
            () -> IForgeMenuType.create(ZoneNameMenu::new));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.areatitle"))
                    .icon(() -> new ItemStack(REGION_WAND.get()))
                    .displayItems((params, output) -> output.accept(REGION_WAND.get()))
                    .build());

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
    }

    private ModRegistry() {
    }
}
