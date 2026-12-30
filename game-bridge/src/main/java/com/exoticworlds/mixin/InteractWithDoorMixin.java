package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.FoldSource;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.exoticworlds.engine.seam.SeamRange;
import com.exoticworlds.engine.seam.SeamSteering;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.InteractWithDoor;

@Mixin(InteractWithDoor.class)
public class InteractWithDoorMixin {
    @WrapOperation(
            method = "*",
            require = 2,
            at = @At(value = "INVOKE",
                    target = InjectionTargets.BLOCK_POS_CLOSER_TO_CENTER_THAN),
            expect = 2)
    private static boolean exotic_worlds$doorReachThroughSeam(BlockPos doorPos, Position bodyPosition, double distanceBlocks,
            Operation<Boolean> original, @Local(argsOnly = true) LivingEntity body) {
        return original.call(doorPos, SeamRange.towardCenterOf(body, doorPos, bodyPosition), distanceBlocks);
    }

    @ModifyExpressionValue(
            method = "closeDoorsThatIHaveOpenedOrPassedThrough",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/pathfinder/Node;asBlockPos()Lnet/minecraft/core/BlockPos;"))
    private static BlockPos exotic_worlds$standingInDoorwayThroughSeam(BlockPos nodePos,
            @Local(argsOnly = true) LivingEntity body, @Local BlockPos doorPos) {
        WorldFold fold = ((FoldSource) body).exotic_worlds$getWrappedFold();
        return NearestCopy.toward(fold, doorPos, nodePos);
    }

    @WrapOperation(
            method = InjectionTargets.INTERACT_WITH_DOOR_OTHER_MOBS_LAMBDA,
            require = 1,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/behavior/InteractWithDoor;"
                            + "isMobComingThroughDoor(Lnet/minecraft/world/entity/ai/Brain;Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean exotic_worlds$otherMobsDoorwayThroughSeam(Brain<?> otherBrain, BlockPos doorPos,
            Operation<Boolean> original, @Local(argsOnly = true) LivingEntity otherMob) {
        return original.call(otherBrain, SeamSteering.nearestCopy(otherMob, doorPos));
    }

    @ModifyVariable(method = "rememberDoorToClose", at = @At("HEAD"), argsOnly = true)
    private static BlockPos exotic_worlds$rememberedDoorCanonical(BlockPos doorPos,
            @Local(argsOnly = true) ServerLevel level) {
        return WorldLoopAttachments.getFold(level).fold(doorPos);
    }
}
