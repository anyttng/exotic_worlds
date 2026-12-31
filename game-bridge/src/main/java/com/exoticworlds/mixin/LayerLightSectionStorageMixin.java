package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.fold.CountedNeighbors;
import com.exoticworlds.engine.level.BoundLevelFold;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LayerLightSectionStorage;

@Mixin(LayerLightSectionStorage.class)
public abstract class LayerLightSectionStorageMixin {
    private static final String COUNTED = "counted";
    private static final String IS_COUNTED_BEFORE = "isCountedBefore";
    private static final int NEIGHBOR_STEP = 1;

    @Shadow
    @Final
    protected LightChunkGetter chunkSource;

    @Unique
    private final BoundLevelFold exotic_worlds$bound = new BoundLevelFold();

    @Inject(method = "<init>", at = @At("RETURN"))
    private void exotic_worlds$bindLevel(CallbackInfo ci) {
        this.exotic_worlds$bound.bind(this.chunkSource.getLevel());
    }

    @WrapOperation(
            method = "updateSectionStatus",
            at = @At(value = "INVOKE", target = InjectionTargets.SECTION_POS_OFFSET))
    private long exotic_worlds$foldNeighborSection(long sectionNode, int stepX, int stepY, int stepZ,
            Operation<Long> original, @Share(COUNTED) LocalRef<CountedNeighbors> counted,
            @Share(IS_COUNTED_BEFORE) LocalBooleanRef isCountedBefore) {
        WorldFold fold = this.exotic_worlds$bound.getFold();
        long neighborNode = fold.foldSectionNodeFrom(sectionNode, original.call(sectionNode, stepX, stepY, stepZ));
        if (!fold.isReachingNeighborTwice()) {
            return neighborNode;
        }

        if (counted.get() == null) {
            counted.set(new CountedNeighbors());
        }

        isCountedBefore.set(!counted.get().tryCount(neighborNode));
        return neighborNode;
    }

    @WrapOperation(
            method = "updateSectionStatus",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/lighting/LayerLightSectionStorage$SectionState;neighborCount(BI)B"))
    private byte exotic_worlds$countNeighborOnce(byte state, int neighborCount, Operation<Byte> original,
            @Local(argsOnly = true) boolean sectionEmpty, @Share(IS_COUNTED_BEFORE) LocalBooleanRef isCountedBefore) {
        int step = sectionEmpty ? -NEIGHBOR_STEP : NEIGHBOR_STEP;
        return original.call(state, isCountedBefore.get() ? neighborCount - step : neighborCount);
    }
}
