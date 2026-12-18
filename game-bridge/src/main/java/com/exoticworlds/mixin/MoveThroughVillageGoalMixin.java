package com.exoticworlds.mixin;

import java.util.Optional;
import java.util.function.Function;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveThroughVillageGoal;

@Mixin(MoveThroughVillageGoal.class)
public class MoveThroughVillageGoalMixin {
    @Shadow
    @Final
    protected PathfinderMob mob;

    @WrapOperation(
            method = {"canContinueToUse", "stop"},
            at = @At(value = "INVOKE",
                    target = InjectionTargets.BLOCK_POS_CLOSER_TO_CENTER_THAN))
    private boolean exotic_worlds$poiArrivalThroughSeam(BlockPos poiPos, Position bodyPosition, double distanceBlocks,
            Operation<Boolean> original) {
        return original.call(poiPos, SeamRange.towardCenterOf(this.mob, poiPos, bodyPosition), distanceBlocks);
    }

    @WrapOperation(
            method = {InjectionTargets.MOVE_THROUGH_VILLAGE_GOAL_CAN_USE_LAMBDA,
                    InjectionTargets.MOVE_THROUGH_VILLAGE_GOAL_CAN_USE_LAMBDA_INTERMEDIARY},
            at = @At(value = "INVOKE",
                    target = "Ljava/util/Optional;map(Ljava/util/function/Function;)Ljava/util/Optional;"))
    private Optional<Double> exotic_worlds$poiScoreThroughSeam(Optional<BlockPos> poiPos,
            Function<BlockPos, Double> score, Operation<Optional<Double>> original,
            @Local(argsOnly = true, ordinal = 0) BlockPos bodyPos) {
        if (poiPos.isEmpty()) {
            return original.call(poiPos, score);
        }

        BlockPos nearPoi = SeamRange.toward(this.mob, bodyPos, poiPos.get());
        return original.call(nearPoi == poiPos.get() ? poiPos : Optional.of(nearPoi), score);
    }
}
