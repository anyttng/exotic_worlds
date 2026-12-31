package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.drive.WeldedBodies;

import net.minecraft.server.level.ServerLevel;

@Mixin(value = WeldedBodies.class, remap = false)
public abstract class WeldedBodiesMixin {
    @WrapOperation(method = "carry",
            at = @At(value = "INVOKE",
                    target = "Lorg/joml/Vector3d;sub(Lorg/joml/Vector3dc;)Lorg/joml/Vector3d;",
                    ordinal = 2))
    private static Vector3d exotic_worlds$stepFromNearestCopy(Vector3d target, Vector3dc lastTarget,
            Operation<Vector3d> original, @Local(argsOnly = true) ServerLevel level) {
        return original.call(target,
                NearestCopy.toward(WorldLoopAttachments.getWrappedFold(level), target, lastTarget));
    }
}
