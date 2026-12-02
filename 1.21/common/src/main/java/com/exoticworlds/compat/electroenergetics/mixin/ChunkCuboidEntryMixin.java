package com.exoticworlds.compat.electroenergetics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.exoticworlds.accessors.FoldHolder;
import com.exoticworlds.compat.electroenergetics.BoxCopies;
import com.exoticworlds.compat.electroenergetics.WireBox;
import com.exoticworlds.compat.electroenergetics.WireChunkKeys;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;

import it.unimi.dsi.fastutil.longs.LongIterator;
import net.minecraft.world.level.ChunkPos;

@Mixin(targets = "com.george_vi.electroenergetics.content.wire.WireSync$ChunkCuboidEntry", remap = false)
public abstract class ChunkCuboidEntryMixin implements FoldHolder, WireBox {
    @Shadow
    public int minX;

    @Shadow
    public int maxX;

    @Shadow
    public int minZ;

    @Shadow
    public int maxZ;

    @Unique
    private WorldFold exotic_worlds$fold = WorldFolds.NOOP;

    @Override
    public WorldFold exotic_worlds$getFold() {
        return this.exotic_worlds$fold;
    }

    @Override
    public void exotic_worlds$setFold(WorldFold fold) {
        this.exotic_worlds$fold = fold;
    }

    @Override
    public ChunkPos exotic_worlds$center() {
        return new ChunkPos(Math.floorDiv(this.minX + this.maxX - 1, 2), Math.floorDiv(this.minZ + this.maxZ - 1, 2));
    }

    @Override
    public int exotic_worlds$radius() {
        return (this.maxX - this.minX - 1) / 2;
    }

    @WrapMethod(method = "includes(II)Z")
    private boolean exotic_worlds$includesNearestCopy(int x, int z, Operation<Boolean> original) {
        ChunkPos seated = BoxCopies.seat(this.exotic_worlds$fold, this.exotic_worlds$center(), this.exotic_worlds$radius(),
                new ChunkPos(x, z));
        return original.call(seated.x, seated.z);
    }

    @ModifyReturnValue(method = "iterator()Lit/unimi/dsi/fastutil/longs/LongIterator;", at = @At("RETURN"))
    private LongIterator exotic_worlds$foldedChunks(LongIterator raw) {
        return WireChunkKeys.of(raw, this.exotic_worlds$fold);
    }
}
