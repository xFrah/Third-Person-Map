package com.fdimo.thirdpersonmaps;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class ThirdPersonMapSync {

    private static final int SYNC_INTERVAL_TICKS = 10;
    private static final double SYNC_RANGE_SQR = 64.0 * 64.0;

    // WeakHashMap entries are automatically cleaned up when observers disconnect.
    private static final Map<ServerPlayer, Map<Object, SyncState>> LAST_SENT = new WeakHashMap<>();
    private static final Map<ServerPlayer, ServerLevel> LAST_LEVEL = new WeakHashMap<>();

    private record SyncState(int colorsHash, int decorationsHash) {
    }

    private ThirdPersonMapSync() {
    }

    public static void onPlayerTick(ServerPlayer player) {
        if ((player.tickCount % SYNC_INTERVAL_TICKS) != 0) {
            return;
        }

        // Changing dimensions recreates the client's ClientLevel and clears its map cache.
        ServerLevel level = crossVersionGetServerLevel(player);
        if (LAST_LEVEL.put(player, level) != level) {
            LAST_SENT.remove(player);
        }

        syncHandIfMap(player, level, player.getMainHandItem());
        syncHandIfMap(player, level, player.getOffhandItem());
    }

    private static void syncHandIfMap(ServerPlayer holder, ServerLevel level, ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Items.FILLED_MAP)) {
            return;
        }

        MapId mapId = crossVersionGetMapId(stack);
        if (mapId == null) {
            return;
        }

        MapItemSavedData mapData = MapItem.getSavedData(mapId, level);
        if (mapData == null) {
            return;
        }

        boolean hashed = false;
        int colorsHash = 0;
        int decorationsHash = 0;
        Packet<?> fullPacket = null;
        Packet<?> decorationsOnlyPacket = null;

        for (ServerPlayer observer : level.players()) {
            if (observer == holder) {
                continue;
            }
            if (observer.distanceToSqr(holder) > SYNC_RANGE_SQR) {
                continue;
            }

            if (!hashed) {
                colorsHash = computeColorsHash(mapData);
                decorationsHash = computeDecorationsHash(mapData);
                hashed = true;
            }

            Map<Object, SyncState> sentForObserver = LAST_SENT.computeIfAbsent(observer, k -> new HashMap<>());
            SyncState prev = sentForObserver.get(mapId);

            boolean colorsChanged = prev == null || prev.colorsHash() != colorsHash;
            boolean decorationsChanged = prev == null || prev.decorationsHash() != decorationsHash;
            if (!colorsChanged && !decorationsChanged) {
                continue;
            }

            Packet<?> packetToSend;
            if (colorsChanged) {
                if (fullPacket == null) {
                    fullPacket = crossVersionCreateMapPacket(mapId, mapData, true);
                }
                packetToSend = fullPacket;
            } else {
                if (decorationsOnlyPacket == null) {
                    decorationsOnlyPacket = crossVersionCreateMapPacket(mapId, mapData, false);
                }
                packetToSend = decorationsOnlyPacket;
            }

            observer.connection.send(packetToSend);
            sentForObserver.put(mapId, new SyncState(colorsHash, decorationsHash));
        }
    }

    private static int computeColorsHash(MapItemSavedData mapData) {
        int hash = Arrays.hashCode(mapData.colors);
        hash = 31 * hash + mapData.scale;
        hash = 31 * hash + (mapData.locked ? 1 : 0);
        return hash;
    }

    private static int computeDecorationsHash(MapItemSavedData mapData) {
        int hash = 1;
        for (MapDecoration decoration : mapData.getDecorations()) {
            hash = 31 * hash + crossVersionDecorationHash(decoration);
        }
        return hash;
    }

    private static int crossVersionDecorationHash(MapDecoration decoration) {
        int hash = decoration.x();
        hash = 31 * hash + decoration.y();
        hash = 31 * hash + decoration.rot();
        hash = 31 * hash + decoration.type().getRegisteredName().hashCode();
        return hash;
    }

    private static MapId crossVersionGetMapId(ItemStack stack) {
        return stack.get(DataComponents.MAP_ID);
    }

    private static ServerLevel crossVersionGetServerLevel(ServerPlayer player) {
        return player.serverLevel();
    }

    private static Packet<?> crossVersionCreateMapPacket(MapId mapId, MapItemSavedData mapData, boolean includeColors) {
        List<MapDecoration> decorations = new ArrayList<>();
        for (MapDecoration decoration : mapData.getDecorations()) {
            decorations.add(decoration);
        }
        MapItemSavedData.MapPatch patch = includeColors
                ? new MapItemSavedData.MapPatch(0, 0, 128, 128, mapData.colors.clone())
                : null;
        return new ClientboundMapItemDataPacket(mapId, mapData.scale, mapData.locked, decorations, patch);
    }
}
