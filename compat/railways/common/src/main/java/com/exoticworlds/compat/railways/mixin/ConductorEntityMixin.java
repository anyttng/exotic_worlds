package com.exoticworlds.compat.railways.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.SeamHit;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.railwayteam.railways.content.conductor.ConductorEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

@Mixin(ConductorEntity.class)
public class ConductorEntityMixin {
    @WrapOperation(method = "canReach",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/core/Vec3i;distToCenterSqr(Lnet/minecraft/core/Position;)D"))
    private double exotic_worlds$reachThroughSeam(Vec3i block, Position position, Operation<Double> original) {
        Entity conductor = (Entity) (Object) this;
        BlockPos anchor = new BlockPos(block.getX(), block.getY(), block.getZ());
        return original.call(block, SeamRange.towardCenterOf(conductor, anchor, position));
    }

    @ModifyArg(method = "onSpyInteract",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/ClipContext;<init>(Lnet/minecraft/world/phys/Vec3;"
                            + "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/ClipContext$Block;"
                            + "Lnet/minecraft/world/level/ClipContext$Fluid;Lnet/minecraft/world/entity/Entity;)V"),
            index = 1)
    private Vec3 exotic_worlds$spyRayThroughSeam(Vec3 blockCenter) {
        Entity conductor = (Entity) (Object) this;
        return SeamRange.toward(conductor, conductor.getEyePosition(), blockCenter);
    }

    @ModifyExpressionValue(method = "onSpyInteract",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)"
                            + "Lnet/minecraft/world/phys/BlockHitResult;"))
    private BlockHitResult exotic_worlds$canonicalSpyHit(BlockHitResult hit) {
        Entity conductor = (Entity) (Object) this;
        return SeamHit.reseat(hit, WorldLoopAttachments.getFold(conductor.level()).foldOriented(hit.getBlockPos()));
    }
}
