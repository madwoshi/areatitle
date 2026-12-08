package com.areatitle.command;

import com.areatitle.server.TitleDispatcher;
import com.areatitle.server.ZoneManager;
import com.areatitle.zone.Zone;
import com.areatitle.zone.ZoneData;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

public final class ZoneCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("areatitle")
                .executes(ctx -> help(ctx.getSource()))
                .then(Commands.literal("help").executes(ctx -> help(ctx.getSource())))
                .then(Commands.literal("list").executes(ctx -> list(ctx.getSource())))
                .then(Commands.literal("zones").executes(ctx -> list(ctx.getSource())))
                .then(Commands.literal("remove")
                        .then(Commands.argument("index", IntegerArgumentType.integer(1))
                                .executes(ctx -> remove(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "index")))))
                .then(Commands.literal("rename")
                        .then(Commands.argument("index", IntegerArgumentType.integer(1))
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(ctx -> rename(ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "index"),
                                                StringArgumentType.getString(ctx, "name"))))))
                .then(Commands.literal("tp")
                        .then(Commands.argument("index", IntegerArgumentType.integer(1))
                                .executes(ctx -> teleport(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "index")))))
                .then(Commands.literal("preview")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("kind", StringArgumentType.word())
                                .executes(ctx -> preview(ctx.getSource(), StringArgumentType.getString(ctx, "kind"))))));
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("areatitle.command.help.header").withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(() -> Component.translatable("areatitle.command.help.list"), false);
        source.sendSuccess(() -> Component.translatable("areatitle.command.help.remove"), false);
        source.sendSuccess(() -> Component.translatable("areatitle.command.help.rename"), false);
        source.sendSuccess(() -> Component.translatable("areatitle.command.help.tp"), false);
        source.sendSuccess(() -> Component.translatable("areatitle.command.help.preview").withStyle(ChatFormatting.DARK_GRAY), false);
        return 1;
    }

    private static int list(CommandSourceStack source) {
        List<Zone> zones = zones(source);
        source.sendSuccess(() -> Component.translatable("areatitle.command.list_header", zones.size())
                .withStyle(ChatFormatting.GOLD), false);
        if (zones.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("areatitle.command.list_empty")
                    .withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        int index = 1;
        for (Zone zone : zones) {
            final int number = index++;
            Component line = Component.literal(number + ". ").withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal(zone.name()).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal("  " + zone.min().toShortString() + " -> "
                            + zone.max().toShortString()).withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("  " + zone.dimension()).withStyle(ChatFormatting.DARK_GRAY));
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }

    private static int remove(CommandSourceStack source, int index) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Zone zone = byIndex(ZoneManager.zones(player), index);
        if (zone == null) {
            source.sendFailure(Component.translatable("areatitle.command.not_found"));
            return 0;
        }
        if (!canEdit(source, player, zone)) {
            return 0;
        }
        if (!ZoneManager.deleteZone(player, zone)) {
            source.sendFailure(Component.translatable("areatitle.command.remove_failed"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("areatitle.command.removed", zone.name()), true);
        return 1;
    }

    private static int rename(CommandSourceStack source, int index, String rawName) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Zone zone = byIndex(ZoneManager.zones(player), index);
        if (zone == null) {
            source.sendFailure(Component.translatable("areatitle.command.not_found"));
            return 0;
        }
        if (!canEdit(source, player, zone)) {
            return 0;
        }
        String name = rawName == null ? "" : rawName.trim().replace("§", "");
        if (name.isBlank()) {
            source.sendFailure(Component.translatable("areatitle.message.name_empty"));
            return 0;
        }
        if (name.length() > 48) {
            name = name.substring(0, 48);
        }
        if (!ZoneManager.renameZone(player, zone, name)) {
            source.sendFailure(Component.translatable("areatitle.command.rename_failed"));
            return 0;
        }
        String finalName = name;
        source.sendSuccess(() -> Component.translatable("areatitle.command.renamed", finalName), true);
        return 1;
    }

    private static int teleport(CommandSourceStack source, int index) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Zone zone = byIndex(ZoneManager.zones(player), index);
        if (zone == null) {
            source.sendFailure(Component.translatable("areatitle.command.not_found"));
            return 0;
        }
        if (!canEdit(source, player, zone)) {
            return 0;
        }
        ResourceLocation id = ResourceLocation.tryParse(zone.dimension());
        ServerLevel level = id == null ? null
                : source.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level == null) {
            source.sendFailure(Component.translatable("areatitle.command.dimension_missing"));
            return 0;
        }
        BlockPos center = new BlockPos(
                (zone.min().getX() + zone.max().getX()) / 2,
                zone.min().getY(),
                (zone.min().getZ() + zone.max().getZ()) / 2);
        player.teleportTo(level, center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D,
                player.getYRot(), player.getXRot());
        source.sendSuccess(() -> Component.translatable("areatitle.command.teleported", zone.name()), true);
        return 1;
    }

    private static int preview(CommandSourceStack source, String kind) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!TitleDispatcher.preview(player, kind)) {
            source.sendFailure(Component.translatable("areatitle.command.preview_unknown"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("areatitle.command.preview_sent", kind), false);
        return 1;
    }

    private static boolean canEdit(CommandSourceStack source, ServerPlayer player, Zone zone) {
        if (source.hasPermission(2) || zone.owner().equals(player.getUUID())) {
            return true;
        }
        source.sendFailure(Component.translatable("areatitle.command.not_owner"));
        return false;
    }

    private static Zone byIndex(List<Zone> zones, int index) {
        int i = index - 1;
        return i >= 0 && i < zones.size() ? zones.get(i) : null;
    }

    private static List<Zone> zones(CommandSourceStack source) {
        if (source.getEntity() instanceof ServerPlayer player) {
            return ZoneManager.zones(player);
        }
        return new ArrayList<>(ZoneData.get(source.getServer()).all());
    }

    private ZoneCommand() {
    }
}
