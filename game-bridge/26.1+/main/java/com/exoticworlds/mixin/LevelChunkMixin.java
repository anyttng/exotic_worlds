package com.exoticworlds.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.SeatedChunk;
import com.exoticworlds.core.fold.transform.FoldOrientation;
import com.exoticworlds.engine.client.SyncedTagFold;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.BlockEntitySeat;
import com.exoticworlds.engine.fold.ChunkFrame;
import com.exoticworlds.engine.fold.ChunkSeat;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;

@Mixin(LevelChunk.class)
public class LevelChunkMixin implements SeatedChunk {
    @Unique
    private static final String FLUID_STATE_AT = "getFluidState(III)Lnet/minecraft/world/level/material/FluidState;";

    @Unique
    private static final String SECTION_FLUID_STATE = "Lnet/minecraft/world/level/chunk/LevelChunkSection;"
            + "getFluidState(III)Lnet/minecraft/world/level/material/FluidState;";

    @Unique
    private @Nullable ChunkPos exotic_worlds$canonicalChunk;

    @Unique
    private FoldOrientation exotic_worlds$toCanonical = FoldOrientation.IDENTITY;

    @Override
    public @Nullable ChunkPos exotic_worlds$getCanonicalChunk() {
        return this.exotic_worlds$canonicalChunk;
    }

    @Override
    public FoldOrientation exotic_worlds$getToCanonical() {
        return this.exotic_worlds$toCanonical;
    }

    @Override
    public void exotic_worlds$setSeat(ChunkPos canonical, FoldOrientation toCanonical) {
        this.exotic_worlds$canonicalChunk = canonical;
        this.exotic_worlds$toCanonical = toCanonical;
    }

    @Shadow
    @Final
    private Level level;

    @ModifyVariable(
            method = {
                    "setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)"
                            + "Lnet/minecraft/world/level/block/state/BlockState;",
                    "getBlockEntity(Lnet/minecraft/core/BlockPos;"
                            + "Lnet/minecraft/world/level/chunk/LevelChunk$EntityCreationType;)"
                            + "Lnet/minecraft/world/level/block/entity/BlockEntity;",
                    "removeBlockEntity",
                    "getBlockEntityNbtForSaving"
            },
            at = @At("HEAD"), argsOnly = true, require = 4)
    private BlockPos exotic_worlds$wrapPos(BlockPos pos) {
        WorldFold fold = WorldLoopAttachments.getFold(this.level);
        if (fold.isWrapped()) {
            return fold.fold(pos);
        }

        return ChunkSeat.onto(WorldLoopAttachments.getClientBoundsFold(this.level),
                ((LevelChunk) (Object) this).getPos(), pos);
    }

    @WrapMethod(method = "getBlockState")
    private BlockState exotic_worlds$readInOwnFrame(BlockPos pos, Operation<BlockState> original) {
        ChunkPos own = ((LevelChunk) (Object) this).getPos();
        if (ChunkSeat.isSittingIn(own, pos.getX(), pos.getZ())) {
            return original.call(pos);
        }

        WorldFold.Folded<BlockPos> seated = ChunkFrame.seat(WorldLoopAttachments.getFold(this.level), own, pos);
        return seated == null
                ? original.call(pos)
                : ChunkFrame.toReader(original.call(seated.value()), seated.orientation());
    }

    @ModifyArg(method = FLUID_STATE_AT, at = @At(value = "INVOKE", target = SECTION_FLUID_STATE), index = 0)
    private int exotic_worlds$seatFluidX(int sectionX,
            @Local(ordinal = 0, argsOnly = true) int x, @Local(ordinal = 2, argsOnly = true) int z) {
        return SectionPos.sectionRelative(BlockPos.getX(this.exotic_worlds$seatFluidColumn(x, z)));
    }

    @ModifyArg(method = FLUID_STATE_AT, at = @At(value = "INVOKE", target = SECTION_FLUID_STATE), index = 2)
    private int exotic_worlds$seatFluidZ(int sectionZ,
            @Local(ordinal = 0, argsOnly = true) int x, @Local(ordinal = 2, argsOnly = true) int z) {
        return SectionPos.sectionRelative(BlockPos.getZ(this.exotic_worlds$seatFluidColumn(x, z)));
    }

    @Unique
    private long exotic_worlds$seatFluidColumn(int x, int z) {
        ChunkPos own = ((LevelChunk) (Object) this).getPos();
        return ChunkSeat.isSittingIn(own, x, z)
                ? BlockPos.asLong(x, 0, z)
                : ChunkFrame.seatColumn(WorldLoopAttachments.getFold(this.level), own, x, z);
    }

    @Inject(method = "setBlockEntity", at = @At("HEAD"))
    private void exotic_worlds$wrapBlockEntityIdentity(BlockEntity blockEntity, CallbackInfo ci) {
        BlockEntitySeat.intoBounds(WorldLoopAttachments.getFold(this.level), blockEntity);
    }

    @WrapOperation(
            method = "lambda$replaceWithPacketData$0",
            at = @At(value = "INVOKE", target = InjectionTargets.TAG_VALUE_INPUT_CREATE))
    private ValueInput exotic_worlds$seatSyncedPositions(ProblemReporter reporter,
            @Coerce HolderGetter.Provider registries, CompoundTag tag, Operation<ValueInput> original,
            @Local BlockEntity blockEntity) {
        return original.call(reporter, registries, SyncedTagFold.inFrameOf(blockEntity, tag));
    }
}
