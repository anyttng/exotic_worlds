package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.loconautics.RailAnchors;
import com.exoticworlds.compat.sable.SableSeamQuery;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.drive.CarriageCollisions;

import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;

@Mixin(value = CarriageCollisions.class, remap = false)
public abstract class CarriageCollisionsMixin {
    @ModifyExpressionValue(method = "within",
            at = @At(value = "INVOKE",
                    target = "Ldev/ryanhcode/sable/sublevel/ServerSubLevel;boundingBox()"
                            + "Ldev/ryanhcode/sable/companion/math/BoundingBox3dc;",
                    ordinal = 1))
    private static @Nullable BoundingBox3dc exotic_worlds$boxNearOtherBox(@Nullable BoundingBox3dc box,
            @Local(argsOnly = true, ordinal = 0) ServerSubLevel other) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(other.getLevel());
        BoundingBox3dc otherBox = other.boundingBox();
        return fold == null || box == null || otherBox == null ? box : SableSeamQuery.nearestCopy(fold, otherBox, box);
    }

    @WrapOperation(method = "contactPoint",
            at = @At(value = "INVOKE", target = "Lorg/joml/Vector3d;add(Lorg/joml/Vector3dc;)Lorg/joml/Vector3d;"))
    private static Vector3d exotic_worlds$positionNearOtherPosition(Vector3d positionA, Vector3dc positionB,
            Operation<Vector3d> original, @Local(argsOnly = true, ordinal = 0) ServerSubLevel body) {
        return original.call(positionA, RailAnchors.nearestCopy(body.getLevel(), positionA, positionB));
    }
}
