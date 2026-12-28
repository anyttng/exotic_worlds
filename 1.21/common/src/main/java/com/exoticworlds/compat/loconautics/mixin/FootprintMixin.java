package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.compat.loconautics.Footprints;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.spacing.Footprint;

import net.minecraft.world.phys.Vec3;

@Mixin(value = Footprint.class, remap = false)
public abstract class FootprintMixin {
    @WrapMethod(method = "horizontalDistance")
    private double exotic_worlds$distanceToNearestCopy(double x, double z, Operation<Double> original) {
        Footprint self = exotic_worlds$self();
        WorldFold fold = Footprints.getWrappedFold(self);
        if (fold == null) {
            return original.call(x, z);
        }

        Vec3 near = fold.nearestCopy(Footprints.getCenter(self), new Vec3(x, self.y(), z));
        return original.call(near.x, near.z);
    }

    @WrapMethod(method = "covers")
    private boolean exotic_worlds$coversNearestCopy(double x, double y, double z, double widen,
            Operation<Boolean> original) {
        Footprint self = exotic_worlds$self();
        WorldFold fold = Footprints.getWrappedFold(self);
        if (fold == null) {
            return original.call(x, y, z, widen);
        }

        Vec3 near = fold.nearestCopy(Footprints.getCenter(self), new Vec3(x, y, z));
        return original.call(near.x, near.y, near.z, widen);
    }

    @ModifyVariable(method = "overlapDepth", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static Footprint exotic_worlds$overlapWithNearestCopy(Footprint other,
            @Local(argsOnly = true, ordinal = 0) Footprint own) {
        return Footprints.nearestCopy(own, other);
    }

    @Unique
    private Footprint exotic_worlds$self() {
        return (Footprint) (Object) this;
    }
}
