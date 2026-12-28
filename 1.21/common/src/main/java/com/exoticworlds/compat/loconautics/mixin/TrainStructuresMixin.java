package com.exoticworlds.compat.loconautics.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.create.CreateSeamFold;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.spawn.PlacementClearance;
import com.lycoris.loconautics.trainphysics.spawn.TrainStructures;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

@Mixin(value = TrainStructures.class, remap = false)
public abstract class TrainStructuresMixin {
    @WrapOperation(method = "anyCartBlocked",
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/trainphysics/spawn/PlacementClearance;between"
                            + "(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)"
                            + "Lcom/lycoris/loconautics/trainphysics/spawn/PlacementClearance$Span;"))
    private static PlacementClearance.@Nullable Span exotic_worlds$spanOverSeam(@Nullable Vec3 rear,
            @Nullable Vec3 front, Operation<PlacementClearance.Span> original,
            @Local(argsOnly = true) ServerLevel level) {
        return original.call(rear,
                rear == null || front == null ? front : CreateSeamFold.nearestCopy(level, rear, front));
    }
}
