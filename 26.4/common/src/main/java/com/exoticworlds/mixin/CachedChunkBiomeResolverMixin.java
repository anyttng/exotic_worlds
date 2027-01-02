package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.accessors.FoldSource;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.core.fold.transform.FoldOrientation;
import com.exoticworlds.engine.fold.FoldedQuart;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.CachedChunkBiomeResolver;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;

@Mixin(CachedChunkBiomeResolver.class)
public class CachedChunkBiomeResolverMixin {
    @Unique
    private static final int FIDDLE_AXES = 3;
    @Unique
    private static final int FIDDLE_X = 0;
    @Unique
    private static final int FIDDLE_Z = 2;

    @Shadow
    @Final
    private static int SIZE;

    @Shadow
    @Final
    private double[] fiddle;

    @Shadow
    @Final
    private int ySize;

    @Shadow
    @Final
    private int minQuartX;

    @Shadow
    @Final
    private int minQuartY;

    @Shadow
    @Final
    private int minQuartZ;

    @Unique
    private WorldFold exotic_worlds$fold = WorldFolds.NOOP;

    @Shadow
    private int getIndex(int quartX, int quartY, int quartZ) {
        throw new AssertionError();
    }

    @WrapOperation(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/biome/CachedChunkBiomeResolver;"
                            + "fill(Lnet/minecraft/world/level/biome/NoiseBiomeResolver;J)V"))
    private void exotic_worlds$fillUnderTheChunksFold(CachedChunkBiomeResolver resolver,
            NoiseBiomeResolver noiseBiomeResolver, long seed, Operation<Void> original,
            @Local(argsOnly = true) ChunkAccess chunk) {
        LevelHeightAccessor height = ((ChunkAccessAccessor) chunk).exotic_worlds$getLevelHeightAccessor();
        WorldFold handed = height instanceof FoldSource source ? source.exotic_worlds$getWrappedFold() : null;
        this.exotic_worlds$fold = handed != null ? handed : WorldLoopAttachments.getFoldIfLevel(height);
        original.call(resolver, noiseBiomeResolver, seed);
    }

    @WrapOperation(
            method = "fill",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/biome/BiomeManager;prepareFiddleSeed(JIII)J"))
    private long exotic_worlds$hashTheFoldedQuart(long seed, int quartX, int quartY, int quartZ,
            Operation<Long> original) {
        if (!this.exotic_worlds$fold.isWrapped()) {
            return original.call(seed, quartX, quartY, quartZ);
        }

        long folded = FoldedQuart.fold(this.exotic_worlds$fold, quartX, quartY, quartZ);
        return original.call(seed, FoldedQuart.x(folded), quartY, FoldedQuart.z(folded));
    }

    @Inject(method = "fill", at = @At("RETURN"))
    private void exotic_worlds$turnFiddlesIntoTheChunksFrame(NoiseBiomeResolver noiseBiomeResolver, long seed,
            CallbackInfo ci) {
        WorldFold fold = this.exotic_worlds$fold;
        if (!fold.isWrapped() || fold.isPreservingLocalIndices()) {
            return;
        }

        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                for (int y = 0; y < this.ySize; y++) {
                    FoldOrientation orientation = FoldedQuart.orientation(fold, this.minQuartX + x,
                            this.minQuartY + y, this.minQuartZ + z);
                    int cell = FIDDLE_AXES * this.getIndex(x, y, z);
                    double fiddleX = this.fiddle[cell + FIDDLE_X];
                    double fiddleZ = this.fiddle[cell + FIDDLE_Z];
                    this.fiddle[cell + FIDDLE_X] = FoldedQuart.fiddleX(orientation, fiddleX, fiddleZ);
                    this.fiddle[cell + FIDDLE_Z] = FoldedQuart.fiddleZ(orientation, fiddleX, fiddleZ);
                }
            }
        }
    }
}
