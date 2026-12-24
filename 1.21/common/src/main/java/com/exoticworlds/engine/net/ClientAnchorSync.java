package com.exoticworlds.engine.net;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.ChunkResender;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.engine.seam.ClientPosition.BorderCenter;
import com.exoticworlds.engine.seam.SeatChanges;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;

public final class ClientAnchorSync {
    public static void refresh(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        if (fold == null) {
            return;
        }

        ClientPosition clientPosition = ClientPosition.of(player);
        if (!clientPosition.isForDimension(level.dimension())) {
            return;
        }

        clientPosition.followCamera(player);
        clientPosition.dropLeftCamera();
        refreshSpawn(player, level, fold, clientPosition);
        refreshBorderCenter(player, level, fold, clientPosition);
        refreshCacheCenter(player, fold, clientPosition);
        refreshStacks(player, level, fold, clientPosition);
    }

    private static void refreshStacks(ServerPlayer player, ServerLevel level, WorldFold fold,
            ClientPosition clientPosition) {
        Vec3 held = clientPosition.getHeldStackAnchor();
        Vec3 mirror = new Vec3(clientPosition.getX(), 0.0, clientPosition.getZ());
        if (Objects.equals(mirror, held)) {
            return;
        }

        clientPosition.setHeldStackAnchor(mirror);
        StackSeatChange change = new StackSeatChange(fold, level.dimension(), held, mirror);
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (change.isResent(inventory.getItem(slot))) {
                player.connection.send(new ClientboundContainerSetSlotPacket(
                        ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, slot, inventory.getItem(slot).copy()));
            }
        }

        AbstractContainerMenu menu = player.containerMenu;
        for (int index = 0; index < menu.slots.size(); index++) {
            Slot slot = menu.slots.get(index);
            if (slot.container != inventory && change.isResent(slot.getItem())) {
                player.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(),
                        index, slot.getItem().copy()));
            }
        }

        if (change.isResent(menu.getCarried())) {
            player.connection.send(new ClientboundContainerSetSlotPacket(ClientboundContainerSetSlotPacket.CARRIED_ITEM,
                    menu.incrementStateId(), ClientboundContainerSetSlotPacket.CARRIED_ITEM, menu.getCarried().copy()));
        }
    }

    private record StackSeatChange(WorldFold fold, ResourceKey<Level> dimension, @Nullable Vec3 held, Vec3 mirror) {
        boolean isResent(ItemStack stack) {
            if (stack.isEmpty()) {
                return false;
            }

            return this.held == null
                    ? ComponentPositions.hasRow(stack)
                    : ComponentPositions.isSeatMoved(stack, this.fold, this.dimension, this.held, this.mirror);
        }
    }

    private static void refreshSpawn(ServerPlayer player, ServerLevel level, WorldFold fold,
            ClientPosition clientPosition) {
        if (!Level.OVERWORLD.equals(level.dimension())) {
            return;
        }

        BlockPos held = clientPosition.getHeldSpawn();
        BlockPos spawnPos = level.getSharedSpawnPos();
        BlockPos want = TranslationContext.nearestCopy(fold, clientPosition, spawnPos);
        if (Objects.equals(want, held)) {
            return;
        }

        player.connection.send(
                new ClientboundSetDefaultSpawnPositionPacket(spawnPos, level.getSharedSpawnAngle()));
    }

    private static void refreshBorderCenter(ServerPlayer player, ServerLevel level, WorldFold fold,
            ClientPosition clientPosition) {
        WorldBorder border = level.getWorldBorder();
        BorderCenter held = clientPosition.getHeldBorderCenter();
        BorderCenter want = ClientboundPacketRewriters.nearestCopyCenter(fold, clientPosition,
                new BorderCenter(border.getCenterX(), border.getCenterZ()));
        if (want.equals(held)) {
            return;
        }

        player.connection.send(new ClientboundSetBorderCenterPacket(border));
    }

    private static void refreshCacheCenter(ServerPlayer player, WorldFold fold, ClientPosition clientPosition) {
        ChunkPos held = clientPosition.getHeldCacheCenter();
        if (held == null || !(player.getChunkTrackingView() instanceof ChunkTrackingView.Positioned view)) {
            return;
        }

        ChunkPos want = TranslationContext.nearestCopy(fold, clientPosition, view.center());
        if (want.equals(held)) {
            return;
        }

        List<ChunkPos> reseated = dropBeforeCacheCenter(player, view, view);
        player.connection.send(new ClientboundSetChunkCacheCenterPacket(view.center().x, view.center().z));
        resendAfterCacheCenter(player, reseated);
    }

    public static List<ChunkPos> dropBeforeCacheCenter(ServerPlayer player, ChunkTrackingView held,
            ChunkTrackingView.Positioned next) {
        ServerLevel level = player.serverLevel();
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        ClientPosition clientPosition = ClientPosition.of(player);
        if (fold == null || fold.isPreservingLocalIndices() || !clientPosition.isForDimension(level.dimension())) {
            return List.of();
        }

        clientPosition.followCamera(player);
        ChunkPos heldCenter = clientPosition.getHeldCacheCenter();
        if (heldCenter == null) {
            return List.of();
        }

        ChunkPos nextCenter = TranslationContext.nearestCopy(fold, clientPosition, next.center());
        int heldDistanceChunks = held instanceof ChunkTrackingView.Positioned view
                ? view.viewDistance()
                : next.viewDistance();
        SeatChanges changes = SeatChanges.between(clientPosition, fold,
                new SeatChanges.Around(heldCenter, TranslationContext.viewReachChunks(heldDistanceChunks), held),
                new SeatChanges.Around(nextCenter, TranslationContext.viewReachChunks(next.viewDistance()), next));
        forgetLeaving(player, changes.leaving());
        if (!changes.reseated().isEmpty()) {
            resenderOf(level).exotic_worlds$dropChunks(player, changes.reseated());
        }
        return changes.reseated();
    }

    private static void forgetLeaving(ServerPlayer player, List<ChunkPos> leaving) {
        if (!player.isAlive()) {
            return;
        }

        for (ChunkPos chunk : leaving) {
            if (!player.connection.chunkSender.isPending(ChunkPositions.pack(chunk))) {
                player.connection.send(new ClientboundForgetLevelChunkPacket(chunk));
            }
        }
    }

    public static void resendAfterCacheCenter(ServerPlayer player, List<ChunkPos> reseated) {
        if (!reseated.isEmpty()) {
            resenderOf(player.serverLevel()).exotic_worlds$resendChunks(player, reseated);
        }
    }

    private static ChunkResender resenderOf(ServerLevel level) {
        return (ChunkResender) (Object) level.getChunkSource().chunkMap;
    }

    private ClientAnchorSync() {
    }
}
