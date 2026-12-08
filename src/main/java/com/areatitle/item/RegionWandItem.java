package com.areatitle.item;

import com.areatitle.network.ModNetwork;
import com.areatitle.server.ZoneManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * First block click sets corner 1, the second sets corner 2 and opens the region
 * editor. Sneak-click restarts the box. Right-clicking the air opens the manager.
 */
public class RegionWandItem extends Item {
    public RegionWandItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (context.getHand() != InteractionHand.MAIN_HAND && player.getMainHandItem().is(this)) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ServerPlayer serverPlayer = (ServerPlayer) player;
        ZoneManager.prepareEditSession(serverPlayer);
        BlockPos clicked = context.getClickedPos();

        if (player.isShiftKeyDown()) {
            ZoneManager.clearCorners(serverPlayer);
            ZoneManager.setCorner1(serverPlayer, clicked);
            serverPlayer.displayClientMessage(Component.translatable("areatitle.message.corner1",
                    clicked.getX(), clicked.getY(), clicked.getZ()), true);
        } else if (ZoneManager.getCorner1(serverPlayer) == null) {
            ZoneManager.setCorner1(serverPlayer, clicked);
            serverPlayer.displayClientMessage(Component.translatable("areatitle.message.corner1",
                    clicked.getX(), clicked.getY(), clicked.getZ()), true);
        } else {
            ZoneManager.setCorner2(serverPlayer, clicked);
            BlockPos first = ZoneManager.getCorner1(serverPlayer);
            ZoneManager.openZoneEditor(serverPlayer, first, clicked);
        }
        ModNetwork.sendSelection(serverPlayer, ZoneManager.getCorner1(serverPlayer), ZoneManager.getCorner2(serverPlayer));
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND && player.getMainHandItem().is(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide()) {
            return InteractionResultHolder.success(stack);
        }
        ServerPlayer serverPlayer = (ServerPlayer) player;
        ZoneManager.openManager(serverPlayer);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.areatitle.region_wand.tooltip1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.areatitle.region_wand.tooltip2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
