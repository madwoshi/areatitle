package com.areatitle.menu;

import com.areatitle.registry.ModRegistry;
import com.areatitle.server.ZoneManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Small naming dialog shown after both wand corners are set.
 */
public class ZoneNameMenu extends AbstractContainerMenu {
    private final BlockPos pos1;
    private final BlockPos pos2;
    private final String dimension;
    private final String initialName;

    public ZoneNameMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos(), buf.readBlockPos(), buf.readUtf(160), buf.readUtf(64));
    }

    public ZoneNameMenu(int id, Inventory inventory, BlockPos pos1, BlockPos pos2, String dimension, String initialName) {
        super(ModRegistry.ZONE_NAME_MENU.get(), id);
        this.pos1 = pos1;
        this.pos2 = pos2;
        this.dimension = dimension;
        this.initialName = initialName;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive()
                && player.level().dimension().location().toString().equals(dimension);
    }

    public void confirm(ServerPlayer player, String rawName) {
        String name = rawName == null ? "" : rawName.trim().replace('\n', ' ').replace('\r', ' ').replace("§", "");
        if (name.isBlank()) {
            player.displayClientMessage(Component.translatable("areatitle.message.name_empty"), true);
            return;
        }
        if (name.length() > 48) {
            name = name.substring(0, 48);
        }
        ZoneManager.createZone(player, name, pos1, pos2);
        player.closeContainer();
    }

    public BlockPos pos1() {
        return pos1;
    }

    public BlockPos pos2() {
        return pos2;
    }

    public String initialName() {
        return initialName;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
