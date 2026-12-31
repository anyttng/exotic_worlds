package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.spawn.PlacementClearance;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

@Mixin(value = PlacementClearance.class, remap = false)
public abstract class PlacementClearanceMixin {
    @WrapOperation(
            method = "blocker(Lnet/minecraft/server/level/ServerLevel;"
                    + "Lcom/lycoris/loconautics/trainphysics/spawn/PlacementClearance$Span;Ljava/util/Set;)"
                    + "Lcom/lycoris/loconautics/trainphysics/SableTrain;",
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/trainphysics/spawn/PlacementClearance;distanceSqr"
                            + "(Lcom/lycoris/loconautics/trainphysics/spawn/PlacementClearance$Span;"
                            + "Lcom/lycoris/loconautics/trainphysics/spawn/PlacementClearance$Span;)D"))
    private static double exotic_worlds$distanceAcrossSeam(PlacementClearance.Span placed,
            PlacementClearance.Span standing, Operation<Double> original,
            @Local(argsOnly = true) ServerLevel level) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        if (fold == null) {
            return original.call(placed, standing);
        }

        Vec3 raw = standing.from().lerp(standing.to(), 0.5);
        Vec3 shift = fold.nearestCopy(placed.from().lerp(placed.to(), 0.5), raw).subtract(raw);
        return original.call(placed,
                new PlacementClearance.Span(standing.from().add(shift), standing.to().add(shift)));
    }
}
