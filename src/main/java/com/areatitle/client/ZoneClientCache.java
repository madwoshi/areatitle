package com.areatitle.client;

import com.areatitle.network.RegionSyncPacket;
import com.areatitle.network.SelectionPacket;
import com.areatitle.network.ZoneView;
import net.minecraft.client.Minecraft;

import java.util.List;

/**
 * Last known region set for the dimension the player is in.
 */
public final class ZoneClientCache {
    private static String dimension = "";
    private static List<ZoneView> zones = List.of();
    private static SelectionPacket selection;

    public static void setRegions(RegionSyncPacket packet) {
        dimension = packet.dimension();
        zones = packet.zones();
    }

    public static void setSelection(SelectionPacket packet) {
        selection = packet;
    }

    public static List<ZoneView> zonesInCurrentDimension() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return List.of();
        }
        String current = minecraft.level.dimension().location().toString();
        return current.equals(dimension) ? zones : List.of();
    }

    public static SelectionPacket selectionInCurrentDimension() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || selection == null) {
            return null;
        }
        String current = minecraft.level.dimension().location().toString();
        return current.equals(selection.dimension()) ? selection : null;
    }

    public static void clear() {
        dimension = "";
        zones = List.of();
        selection = null;
    }

    private ZoneClientCache() {
    }
}
