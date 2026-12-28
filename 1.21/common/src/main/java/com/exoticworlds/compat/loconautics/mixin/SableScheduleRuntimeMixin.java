package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.content.schedule.SableScheduleRuntime;
import com.lycoris.loconautics.trainphysics.SableTrain;

import net.minecraft.world.phys.Vec3;

@Mixin(value = SableScheduleRuntime.class, remap = false)
public abstract class SableScheduleRuntimeMixin {
    @Shadow
    private SableTrain train;

    @ModifyExpressionValue(method = "wagonDirection",
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/common/train/TrainStatusChat;bodyPosition"
                            + "(Lcom/lycoris/loconautics/trainphysics/SableTrain;)Lorg/joml/Vector3d;",
                    ordinal = 1))
    private @Nullable Vector3d exotic_worlds$wagonNearestToTrain(@Nullable Vector3d wagon,
            @Local(ordinal = 0) Vector3d here) {
        if (wagon == null) {
            return null;
        }

        Vector3dc nearest = RailAnchors.nearestCopy(this.train.level(), here, wagon);
        return nearest == wagon ? wagon : new Vector3d(nearest);
    }

    @WrapOperation(method = "reportNextJunction",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private Vec3 exotic_worlds$hopToNearestNode(Vec3 to, Vec3 from, Operation<Vec3> original) {
        return original.call(CreateSeamFold.nearestCopy(this.train.level(), from, to), from);
    }
}
