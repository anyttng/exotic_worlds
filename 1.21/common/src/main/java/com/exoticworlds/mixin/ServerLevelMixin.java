package com.exoticworlds.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.accessors.LevelBindable;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.net.ListenerCopies;
import com.exoticworlds.engine.net.MeasuredReach;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.seam.SeamSnap;
import com.exoticworlds.engine.level.SeamRespawnData;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.phys.Vec3;

@Mixin(ServerLevel.class)
public class ServerLevelMixin {
    @Unique
    private static final double PARTICLE_RANGE_BLOCKS = 32.0;

    @Unique
    private static final double OVERRIDDEN_PARTICLE_RANGE_BLOCKS = 512.0;

    @Unique
    private static final double EXPLOSION_RANGE_BLOCKS = 64.0;

    @Shadow
    @Final
    private PersistentEntitySectionManager<Entity> entityManager;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void exotic_worlds$bindLevelToTickContainers(CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        ((LevelBindable) level.getBlockTicks()).exotic_worlds$bindLevel(level);
        ((LevelBindable) level.getFluidTicks()).exotic_worlds$bindLevel(level);
        ((LevelBindable) level.getRaids()).exotic_worlds$bindLevel(level);
        ((LevelBindable) this.entityManager).exotic_worlds$bindLevel(level);
        ((LevelBindable) level.getPathTypeCache()).exotic_worlds$bindLevel(level);
    }

    @Inject(method = "tickNonPassenger", at = @At("TAIL"))
    private void exotic_worlds$wrapEntityIntoBounds(Entity entity, CallbackInfo ci) {
        if (!(entity instanceof Player)) {
            SeamSnap.trySnapIntoBounds(entity);
        }
    }

    @ModifyVariable(method = "setDefaultSpawnPos(Lnet/minecraft/core/BlockPos;F)V", at = @At("HEAD"), argsOnly = true)
    private BlockPos exotic_worlds$storeWorldSpawnInsideBounds(BlockPos spawnPos) {
        return SeamRespawnData.insideBounds((ServerLevel) (Object) this, spawnPos);
    }

    @WrapMethod(method = "sendParticles(Lnet/minecraft/server/level/ServerPlayer;ZDDDLnet/minecraft/network/protocol/Packet;)Z")
    private boolean exotic_worlds$particlesThroughSeam(ServerPlayer player, boolean overrideLimiter, double x, double y, double z,
            Packet<?> packet, Operation<Boolean> original) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold((ServerLevel) (Object) this);
        if (fold == null) {
            return original.call(player, overrideLimiter, x, y, z, packet);
        }

        double rangeBlocks = overrideLimiter ? OVERRIDDEN_PARTICLE_RANGE_BLOCKS : PARTICLE_RANGE_BLOCKS;
        Vec3 nearest = fold.nearestCopy(player.position(), new Vec3(x, y, z));
        try (MeasuredReach ignored = MeasuredReach.measuring(rangeBlocks)) {
            return original.call(player, overrideLimiter, nearest.x, nearest.y, nearest.z, packet);
        }
    }

    @WrapOperation(
            method = "explode",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;"
                            + "send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void exotic_worlds$measureExplosionReach(ServerGamePacketListenerImpl connection, Packet<?> packet,
            Operation<Void> original) {
        try (MeasuredReach ignored = MeasuredReach.measuring(EXPLOSION_RANGE_BLOCKS)) {
            original.call(connection, packet);
        }
    }

    @WrapMethod(method = "destroyBlockProgress")
    private void exotic_worlds$blockCracksThroughSeam(int id, BlockPos blockPos, int progress, Operation<Void> original) {
        ServerLevel level = (ServerLevel) (Object) this;
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        if (fold == null) {
            original.call(id, blockPos, progress);
            return;
        }

        List<BlockPos> copies = ListenerCopies.nearestTo(fold, level.getServer().getPlayerList().getPlayers(),
                player -> player.level() == level && player.getId() != id, blockPos);
        for (BlockPos copy : copies) {
            original.call(id, copy, progress);
        }
    }

    @WrapMethod(method = "tickPrecipitation")
    private void exotic_worlds$bindPrecipitationFold(BlockPos pos, Operation<Void> original) {
        WorldFold fold = WorldLoopAttachments.getFold((ServerLevel) (Object) this);
        try (GenerationFoldContext.Context.FoldScope scope = GenerationFoldContext.getContext().withFold(fold)) {
            original.call(pos);
        }
    }
}
