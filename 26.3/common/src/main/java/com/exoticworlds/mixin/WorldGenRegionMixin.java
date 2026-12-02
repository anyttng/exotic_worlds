package com.exoticworlds.mixin;

import java.util.function.Function;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.accessors.LevelHolder;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.ChunkFrame;
import com.exoticworlds.engine.gen.ChunkFrameTicks;
import com.exoticworlds.engine.gen.RegionReach;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.ticks.LevelTickAccess;
import net.minecraft.world.ticks.TickContainerAccess;

@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionMixin implements LevelHolder {
    @Unique
    private static final String NEW_BLOCK_ENTITY =
            "Lnet/minecraft/world/level/block/EntityBlock;newBlockEntity(Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/entity/BlockEntity;";

    @Shadow
    @Final
    private ServerLevel level;

    @Shadow
    @Final
    private ChunkAccess center;

    @Shadow
    @Final
    private ChunkStep generatingStep;

    @Unique
    private @Nullable LevelTickAccess<Block> exotic_worlds$blockTicks;

    @Unique
    private @Nullable LevelTickAccess<Fluid> exotic_worlds$fluidTicks;

    @Override
    public ServerLevel exotic_worlds$getLevel() {
        return this.level;
    }

    @Unique
    private @Nullable ChunkPos exotic_worlds$nearestPastTheReach(int chunkX, int chunkZ) {
        return RegionReach.nearestPastTheReach(WorldLoopAttachments.getWrappedFold(this.level),
                this.center.getPos(), this.generatingStep.directDependencies().size(), chunkX, chunkZ);
    }

    @WrapMethod(
            method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;")
    private @Nullable ChunkAccess exotic_worlds$chunkNearestTheGeneratingChunk(int chunkX, int chunkZ,
            ChunkStatus targetStatus, boolean loadOrGenerate, Operation<@Nullable ChunkAccess> original) {
        ChunkPos nearest = this.exotic_worlds$nearestPastTheReach(chunkX, chunkZ);
        return nearest == null
                ? original.call(chunkX, chunkZ, targetStatus, loadOrGenerate)
                : original.call(nearest.x(), nearest.z(), targetStatus, loadOrGenerate);
    }

    @WrapMethod(method = "isWithinWriteZone(II)Z")
    private boolean exotic_worlds$writeZoneThroughTheSeam(int chunkX, int chunkZ, Operation<Boolean> original) {
        ChunkPos nearest = this.exotic_worlds$nearestPastTheReach(chunkX, chunkZ);
        return nearest == null
                ? original.call(chunkX, chunkZ)
                : original.call(nearest.x(), nearest.z());
    }

    @WrapMethod(method = "ensureCanWrite")
    private boolean exotic_worlds$writeGateThroughTheSeam(BlockPos pos, Operation<Boolean> original) {
        ChunkPos nearest = this.exotic_worlds$nearestPastTheReach(
                SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
        return nearest == null
                ? original.call(pos)
                : original.call(WorldLoopAttachments.getFold(this.level).reseat(pos, nearest));
    }

    @WrapMethod(method = "hasChunk")
    private boolean exotic_worlds$holdsTheChunkNearestTheGeneratingChunk(int chunkX, int chunkZ,
            Operation<Boolean> original) {
        ChunkPos nearest = this.exotic_worlds$nearestPastTheReach(chunkX, chunkZ);
        return nearest == null
                ? original.call(chunkX, chunkZ)
                : original.call(nearest.x(), nearest.z());
    }

    @Unique
    private BlockPos exotic_worlds$keyIn(ChunkAccess chunk, BlockPos pos) {
        return WorldLoopAttachments.getFold(this.level).reseat(pos, chunk.getPos());
    }

    @ModifyVariable(method = "setBlock", at = @At("HEAD"), argsOnly = true)
    private BlockState exotic_worlds$turnPlacedState(BlockState state, @Local(argsOnly = true) BlockPos pos) {
        return ChunkFrame.toChunk(WorldLoopAttachments.getFold(this.level), pos, state);
    }

    @WrapOperation(
            method = "getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/ChunkAccess;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private int exotic_worlds$heightInChunkFrame(ChunkAccess chunk, Heightmap.Types type, int localX, int localZ,
            Operation<Integer> original, @Local(argsOnly = true, ordinal = 0) int x,
            @Local(argsOnly = true, ordinal = 1) int z) {
        long seated = ChunkFrame.seatColumn(WorldLoopAttachments.getFold(this.level), chunk.getPos(), x, z);
        return original.call(chunk, type,
                SectionPos.sectionRelative(BlockPos.getX(seated)), SectionPos.sectionRelative(BlockPos.getZ(seated)));
    }

    @WrapOperation(
            method = "setBlock",
            at = @At(value = "INVOKE", target = NEW_BLOCK_ENTITY))
    private @Nullable BlockEntity exotic_worlds$createBlockEntityInChunkFrame(
            EntityBlock block, BlockPos pos, BlockState state, Operation<BlockEntity> original, @Local ChunkAccess chunk) {
        return original.call(block, this.exotic_worlds$keyIn(chunk, pos), state);
    }

    @WrapOperation(
            method = "setBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/ChunkAccess;removeBlockEntity(Lnet/minecraft/core/BlockPos;)V"))
    private void exotic_worlds$removeBlockEntityInChunkFrame(ChunkAccess chunk, BlockPos pos, Operation<Void> original) {
        original.call(chunk, this.exotic_worlds$keyIn(chunk, pos));
    }

    @WrapOperation(
            method = "setBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/ChunkAccess;setBlockEntityNbt(Lnet/minecraft/nbt/CompoundTag;)V"))
    private void exotic_worlds$storeNbtInChunkFrame(ChunkAccess chunk, CompoundTag tag, Operation<Void> original, @Local BlockPos pos) {
        BlockPos key = this.exotic_worlds$keyIn(chunk, pos);
        tag.putInt("x", key.getX());
        tag.putInt("z", key.getZ());
        original.call(chunk, tag);
    }

    @WrapOperation(
            method = "setBlock",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;updatePOIOnBlockStateChange(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void exotic_worlds$updatePoiInChunkFrame(
            ServerLevel level, BlockPos pos, BlockState oldState, BlockState newState, Operation<Void> original, @Local ChunkAccess chunk) {
        original.call(level, this.exotic_worlds$keyIn(chunk, pos), oldState, newState);
    }

    @WrapOperation(
            method = "getBlockEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/ChunkAccess;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    private @Nullable BlockEntity exotic_worlds$readBlockEntityInChunkFrame(
            ChunkAccess chunk, BlockPos pos, Operation<BlockEntity> original) {
        return original.call(chunk, this.exotic_worlds$keyIn(chunk, pos));
    }

    @WrapOperation(
            method = "getBlockEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/ChunkAccess;getBlockEntityNbt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/nbt/CompoundTag;"))
    private @Nullable CompoundTag exotic_worlds$readBlockEntityNbtInChunkFrame(
            ChunkAccess chunk, BlockPos pos, Operation<CompoundTag> original) {
        return original.call(chunk, this.exotic_worlds$keyIn(chunk, pos));
    }

    @WrapOperation(
            method = "getBlockEntity",
            at = @At(value = "INVOKE", target = NEW_BLOCK_ENTITY))
    private @Nullable BlockEntity exotic_worlds$rebuildBlockEntityInChunkFrame(
            EntityBlock block, BlockPos pos, BlockState state, Operation<BlockEntity> original, @Local ChunkAccess chunk) {
        return original.call(block, this.exotic_worlds$keyIn(chunk, pos), state);
    }

    @WrapOperation(
            method = "getBlockEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/entity/BlockEntity;loadStatic(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    private @Nullable BlockEntity exotic_worlds$loadBlockEntityInChunkFrame(
            BlockPos pos,
            BlockState state,
            CompoundTag tag,
            HolderLookup.Provider registries,
            Operation<BlockEntity> original,
            @Local ChunkAccess chunk) {
        return original.call(this.exotic_worlds$keyIn(chunk, pos), state, tag, registries);
    }

    @ModifyReturnValue(method = "getBlockTicks", at = @At("RETURN"))
    private LevelTickAccess<Block> exotic_worlds$blockTicksInChunkFrame(LevelTickAccess<Block> ticks) {
        if (WorldLoopAttachments.getWrappedFold(this.level) == null) {
            return ticks;
        }

        if (this.exotic_worlds$blockTicks == null) {
            this.exotic_worlds$blockTicks = this.exotic_worlds$ticksInChunkFrame(ticks, ChunkAccess::getBlockTicks);
        }

        return this.exotic_worlds$blockTicks;
    }

    @ModifyReturnValue(method = "getFluidTicks", at = @At("RETURN"))
    private LevelTickAccess<Fluid> exotic_worlds$fluidTicksInChunkFrame(LevelTickAccess<Fluid> ticks) {
        if (WorldLoopAttachments.getWrappedFold(this.level) == null) {
            return ticks;
        }

        if (this.exotic_worlds$fluidTicks == null) {
            this.exotic_worlds$fluidTicks = this.exotic_worlds$ticksInChunkFrame(ticks, ChunkAccess::getFluidTicks);
        }

        return this.exotic_worlds$fluidTicks;
    }

    @Unique
    private <T> LevelTickAccess<T> exotic_worlds$ticksInChunkFrame(LevelTickAccess<T> ticks,
            Function<ChunkAccess, TickContainerAccess<T>> containerOf) {
        WorldGenRegion region = (WorldGenRegion) (Object) this;
        return new ChunkFrameTicks<>(ticks, pos -> region.getChunk(pos), containerOf,
                (chunk, pos) -> this.exotic_worlds$keyIn(chunk, pos));
    }

    @WrapOperation(
            method = "addFreshEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/chunk/ChunkAccess;addEntity(Lnet/minecraft/world/entity/Entity;)V"))
    private void exotic_worlds$addEntityInChunkFrame(ChunkAccess chunk, Entity entity, Operation<Void> original) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(this.level);
        if (fold != null && fold.isOver(entity.position())) {
            entity.setPos(fold.fold(entity.position()));
        }

        original.call(chunk, entity);
    }
}
