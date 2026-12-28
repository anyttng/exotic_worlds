package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.create.CreateSeamFold;
import com.exoticworlds.core.JomlVectors;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lycoris.loconautics.common.sable.TrackHostFrames;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(value = TrackHostFrames.Frame.class, remap = false)
public abstract class TrackHostFrameMixin {
    @Shadow
    @Final
    private ResourceKey<Level> dimension;

    @WrapOperation(method = "pose",
            at = @At(value = "INVOKE", target = "Lorg/joml/Vector3d;sub(DDD)Lorg/joml/Vector3d;"))
    private Vector3d exotic_worlds$offsetFromNearestAxis(Vector3d position, double axisX, double axisY, double axisZ,
            Operation<Vector3d> original) {
        WorldFold fold = CreateSeamFold.getWrappedFold(null, this.dimension);
        Vector3d seated = fold == null
                ? position
                : JomlVectors.seat(fold, new Vec3(axisX, axisY, axisZ), position);
        return original.call(seated, axisX, axisY, axisZ);
    }
}
