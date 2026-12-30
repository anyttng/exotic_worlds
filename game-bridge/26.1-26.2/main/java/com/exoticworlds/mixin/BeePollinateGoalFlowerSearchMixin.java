package com.exoticworlds.mixin;

import java.util.stream.StreamSupport;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.accessors.FoldSource;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.bee.Bee;

@Mixin(targets = "net.minecraft.world.entity.animal.bee.Bee$BeePollinateGoal")
public class BeePollinateGoalFlowerSearchMixin {
    @Shadow(aliases = "this$0")
    @Final
    private Bee bee;

    @ModifyExpressionValue(
            method = "findNearbyFlower",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/core/BlockPos;withinManhattan"
                            + "(Lnet/minecraft/core/BlockPos;III)Ljava/lang/Iterable;"))
    private Iterable<BlockPos> exotic_worlds$flowerCandidatesThroughSeam(Iterable<BlockPos> candidates) {
        WorldFold fold = ((FoldSource) this.bee).exotic_worlds$getWrappedFold();
        if (fold == null) {
            return candidates;
        }

        return () -> StreamSupport.stream(candidates.spliterator(), false)
                .map(fold::fold)
                .iterator();
    }
}
